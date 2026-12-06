package com.botanix;

import com.botanix.app.BotaniXApp;
import com.botanix.utils.OpenCVLoader;

/**
 * Non-Application launcher entry point so Eclipse IDE "Run As -> Java Application"
 * works seamlessly on Java 17 without extra --module-path VM arguments.
 */
public class Main {

    public static void main(String[] args) {
        OpenCVLoader.load();
        System.out.println("[BotaniX AR] " + OpenCVLoader.getStatusMessage());
        BotaniXApp.launchApp(args);
    }
}
