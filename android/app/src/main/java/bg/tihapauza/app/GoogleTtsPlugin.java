package bg.tihapauza.app;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Говори с българския глас на Google („com.google.android.tts“), дори ако в телефона
 * по подразбиране е избран друг синтез (напр. на Xiaomi).
 */
@CapacitorPlugin(name = "GoogleTts")
public class GoogleTtsPlugin extends Plugin {
    static final String GOOGLE = "com.google.android.tts";
    static final Locale BG = new Locale("bg", "BG");

    private TextToSpeech tts;
    private boolean ready = false;
    private boolean usingGoogle = false;
    private final List<Runnable> waiting = new ArrayList<>();
    private final Map<String, PluginCall> pending = new HashMap<>();

    @Override
    public void load() {
        usingGoogle = isInstalled(GOOGLE);
        TextToSpeech.OnInitListener init = status -> {
            ready = status == TextToSpeech.SUCCESS;
            if (ready) {
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) { finish(id); }
                    @Override public void onError(String id) { finish(id); }
                    @Override public void onStop(String id, boolean interrupted) { finish(id); }
                });
            }
            List<Runnable> run = new ArrayList<>(waiting);
            waiting.clear();
            for (Runnable r : run) r.run();
        };
        tts = usingGoogle ? new TextToSpeech(getContext(), init, GOOGLE) : new TextToSpeech(getContext(), init);
    }

    private boolean isInstalled(String pkg) {
        try { getContext().getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private void whenReady(Runnable r) {
        if (ready || tts == null) r.run(); else waiting.add(r);
    }

    private synchronized void finish(String id) {
        PluginCall c = pending.remove(id);
        if (c != null) c.resolve();
    }

    @PluginMethod
    public void getInfo(PluginCall call) {
        whenReady(() -> {
            JSObject o = new JSObject();
            o.put("google", usingGoogle);
            o.put("ready", ready);
            boolean bg = ready && tts.isLanguageAvailable(BG) >= TextToSpeech.LANG_AVAILABLE;
            o.put("bulgarian", bg);
            JSArray list = new JSArray();
            if (ready && tts.getVoices() != null) {
                for (Voice v : tts.getVoices()) {
                    Locale l = v.getLocale();
                    if (l == null) continue;
                    boolean isBg = "bg".equals(l.getLanguage());
                    boolean isEn = "en".equals(l.getLanguage()) && ("US".equals(l.getCountry()) || "GB".equals(l.getCountry()));
                    if (!isBg && !isEn) continue;
                    JSObject x = new JSObject();
                    x.put("name", v.getName());
                    x.put("network", v.isNetworkConnectionRequired());
                    x.put("quality", v.getQuality());
                    x.put("lang", l.getLanguage());
                    x.put("country", l.getCountry());
                    list.put(x);
                }
            }
            o.put("voices", list);
            call.resolve(o);
        });
    }

    @PluginMethod
    public void speak(PluginCall call) {
        final String text = call.getString("text", "");
        final float rate = call.getFloat("rate", 1.0f);
        final float volume = call.getFloat("volume", 1.0f);
        final String voiceName = call.getString("voice", "");
        final String lang = call.getString("lang", "bg");
        whenReady(() -> {
            if (!ready) { call.reject("Синтезът на реч не е готов"); return; }
            tts.setLanguage("en".equals(lang) ? Locale.US : BG);
            if (voiceName != null && !voiceName.isEmpty() && tts.getVoices() != null) {
                for (Voice v : tts.getVoices()) if (voiceName.equals(v.getName())) { tts.setVoice(v); break; }
            }
            tts.setSpeechRate(rate);
            Bundle p = new Bundle();
            p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume);
            String id = UUID.randomUUID().toString();
            synchronized (this) { pending.put(id, call); }
            int r = tts.speak(text, TextToSpeech.QUEUE_FLUSH, p, id);
            if (r == TextToSpeech.ERROR) { synchronized (this) { pending.remove(id); } call.reject("Грешка при говорене"); }
        });
    }

    @PluginMethod
    public void stop(PluginCall call) {
        if (tts != null) tts.stop();
        synchronized (this) {
            for (PluginCall c : pending.values()) c.resolve();
            pending.clear();
        }
        call.resolve();
    }

    /** Отваря изтеглянето на гласове на Google; ако не стане – настройките за синтез на реч. */
    @PluginMethod
    public void installVoices(PluginCall call) {
        Intent i = new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
        if (usingGoogle) i.setPackage(GOOGLE);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { getContext().startActivity(i); call.resolve(); return; } catch (Exception ignored) {}
        try {
            Intent s = new Intent("com.android.settings.TTS_SETTINGS");
            s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(s);
            call.resolve();
        } catch (Exception e) { call.reject("Телефонът не позволи да се отвори"); }
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        try {
            Intent s = new Intent("com.android.settings.TTS_SETTINGS");
            s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(s);
            call.resolve();
        } catch (Exception e) { call.reject("Телефонът не позволи да се отвори"); }
    }

    @Override
    protected void handleOnDestroy() {
        if (tts != null) tts.shutdown();
        tts = null;
    }
}
