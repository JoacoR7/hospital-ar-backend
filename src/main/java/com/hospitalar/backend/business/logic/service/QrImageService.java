package com.hospitalar.backend.business.logic.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
public class QrImageService {
    public byte[] png(String value) {
        try {
            BitMatrix matrix = matrix(value);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("No se pudo generar el QR", e);
        }
    }

    public byte[] svg(String value) {
        try {
            BitMatrix matrix = matrix(value);
            StringBuilder svg = new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 320 320\" shape-rendering=\"crispEdges\"><rect width=\"100%\" height=\"100%\" fill=\"white\"/><path d=\"");
            for (int y = 0; y < matrix.getHeight(); y++) {
                for (int x = 0; x < matrix.getWidth(); x++) {
                    if (matrix.get(x, y)) svg.append('M').append(x).append(' ').append(y).append("h1v1h-1z");
                }
            }
            svg.append("\" transform=\"scale(").append(320.0 / matrix.getWidth()).append(")\" fill=\"black\"/></svg>");
            return svg.toString().getBytes(StandardCharsets.UTF_8);
        } catch (WriterException e) {
            throw new IllegalStateException("No se pudo generar el QR", e);
        }
    }

    private BitMatrix matrix(String value) throws WriterException {
        return new QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 320, 320);
    }
}
