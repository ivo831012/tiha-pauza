package bg.tihapauza.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(BackgroundSessionPlugin.class);
        registerPlugin(GoogleTtsPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
