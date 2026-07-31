package com.moyang.mapediter;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.mapeditor.MainEditor;

// Please note that on macOS your application needs to be started with the -XstartOnFirstThread JVM argument
public class DesktopLauncher {
	public static void main (String[] arg) {
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setForegroundFPS(120);

		config.setWindowedMode(1080,1920);
		config.setTitle("Rusted Warfare Map Editor");
		new Lwjgl3Application(new MainEditor(), config);
	}
}
