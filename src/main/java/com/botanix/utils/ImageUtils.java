package com.botanix.utils;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.imgproc.Imgproc;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;

/**
 * High-efficiency image conversion utilities between OpenCV Mat, AWT BufferedImage, and JavaFX Image.
 * Supports reusable buffer paths to minimize GC pressure during live webcam streaming.
 */
public final class ImageUtils {

    private ImageUtils() {
    }

    public static Image matToFXImage(Mat bgrMat) {
        if (bgrMat == null || bgrMat.empty()) {
            return null;
        }
        Mat bgra = new Mat();
        try {
            convertToBgra(bgrMat, bgra);
            int width = bgra.cols();
            int height = bgra.rows();
            byte[] buffer = new byte[width * height * 4];
            bgra.get(0, 0, buffer);
            WritableImage image = new WritableImage(width, height);
            image.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getByteBgraInstance(), buffer, 0, width * 4);
            return image;
        } finally {
            bgra.release();
        }
    }

    /**
     * Copies a BGR/Gray Mat into a pre-allocated byte[] BGRA buffer for zero-churn FX UI updates.
     */
    public static byte[] copyMatToBgraBuffer(Mat srcMat, Mat scratchBgra, byte[] reusableBuffer) {
        if (srcMat == null || srcMat.empty()) {
            return reusableBuffer;
        }
        convertToBgra(srcMat, scratchBgra);
        int needed = scratchBgra.cols() * scratchBgra.rows() * 4;
        byte[] out = (reusableBuffer != null && reusableBuffer.length == needed)
                ? reusableBuffer
                : new byte[needed];
        scratchBgra.get(0, 0, out);
        return out;
    }

    public static WritableImage writeBgraBufferToImage(WritableImage target, byte[] bgraBuffer, int width, int height) {
        if (bgraBuffer == null || width <= 0 || height <= 0) {
            return target;
        }
        WritableImage img = (target != null && (int) target.getWidth() == width && (int) target.getHeight() == height)
                ? target
                : new WritableImage(width, height);
        img.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getByteBgraInstance(), bgraBuffer, 0, width * 4);
        return img;
    }

    private static void convertToBgra(Mat src, Mat dst) {
        if (src.channels() == 1) {
            Imgproc.cvtColor(src, dst, Imgproc.COLOR_GRAY2BGRA);
        } else if (src.channels() == 3) {
            Imgproc.cvtColor(src, dst, Imgproc.COLOR_BGR2BGRA);
        } else {
            src.copyTo(dst);
        }
    }

    public static Mat bufferedImageToMat(BufferedImage bi) {
        BufferedImage converted = new BufferedImage(bi.getWidth(), bi.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
        Graphics2D g = converted.createGraphics();
        try {
            g.drawImage(bi, 0, 0, null);
        } finally {
            g.dispose();
        }
        byte[] pixels = ((DataBufferByte) converted.getRaster().getDataBuffer()).getData();
        Mat mat = new Mat(converted.getHeight(), converted.getWidth(), CvType.CV_8UC3);
        mat.put(0, 0, pixels);
        return mat;
    }
}
