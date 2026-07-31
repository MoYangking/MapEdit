package com.moyang.mapediter;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;
import android.Manifest;
import android.content.pm.PackageManager;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.mapeditor.MainEditor;

public class AndroidLauncher extends AndroidApplication {
	private static final int REQUEST_MANAGE_ALL_FILES = 2296;

	@Override
	protected void onCreate (Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
		config.useAccelerometer = false;
		config.useCompass = false;
		config.useGyroscope = false;
		config.useRotationVectorSensor = false;
		config.useImmersiveMode = true;

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			if (!android.os.Environment.isExternalStorageManager()) {
				Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
				intent.setData(Uri.parse("package:" + getPackageName()));
				startActivityForResult(intent, REQUEST_MANAGE_ALL_FILES);
				Toast.makeText(this, "请授予所有文件访问权限", Toast.LENGTH_LONG).show();
			}
		} else {
			if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
				requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
			}
		}

		initialize(new MainEditor(), config);
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == REQUEST_MANAGE_ALL_FILES) {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
				if (!android.os.Environment.isExternalStorageManager()) {
					Toast.makeText(this, "未获得所有文件访问权限，部分功能可能无法使用", Toast.LENGTH_LONG).show();
				}
			}
		}
	}
}