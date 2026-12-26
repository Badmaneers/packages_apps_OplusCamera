package com.oplus.inner.hardware.camera2;

import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.params.InputConfiguration;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.os.Handler;
import java.util.List;
import java.util.concurrent.Executor;

public class CameraDeviceWrapper {
    public static void createCustomCaptureSession(
            CameraDevice device,
            InputConfiguration inputConfig,
            List<OutputConfiguration> outputs,
            int operatingMode,
            CameraCaptureSession.StateCallback callback,
            Handler handler) throws CameraAccessException {
        Executor executor = command -> {
            if (handler != null) {
                handler.post(command);
            } else {
                command.run();
            }
        };
        SessionConfiguration config = new SessionConfiguration(
                operatingMode, outputs, executor, callback);
        if (inputConfig != null) {
            config.setInputConfiguration(inputConfig);
        }
        device.createCaptureSession(config);
    }
}
