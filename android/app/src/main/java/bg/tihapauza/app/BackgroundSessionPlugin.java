package bg.tihapauza.app;

import android.content.Intent;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** JS: BackgroundSession.start({ title, text }), stop(), събитие „stop“ от бутона в известието. */
@CapacitorPlugin(name = "BackgroundSession")
public class BackgroundSessionPlugin extends Plugin {

    @Override
    public void load() {
        SessionService.listener = () -> {
            if (getActivity() != null) getActivity().runOnUiThread(() -> notifyListeners("stop", new JSObject()));
        };
    }

    @PluginMethod
    public void start(PluginCall call) {
        Intent i = new Intent(getContext(), SessionService.class);
        i.putExtra("title", call.getString("title", "Тиха пауза"));
        i.putExtra("text", call.getString("text", ""));
        try {
            ContextCompat.startForegroundService(getContext(), i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Не успях да стартирам фоновата сесия: " + e.getMessage());
        }
    }

    @PluginMethod
    public void stop(PluginCall call) {
        getContext().stopService(new Intent(getContext(), SessionService.class));
        call.resolve();
    }
}
