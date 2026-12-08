package com.hospitalar.backend.config;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Genera los adjuntos ficticios de los datos locales para no versionar binarios. */
final class DemoDocuments {
    private static final Color INK = new Color(18, 43, 57);
    private static final Color TEAL = new Color(14, 115, 110);
    private static final Color GRAY = new Color(87, 106, 117);
    private static final Color LINE = new Color(212, 224, 228);

    /** Fila de un informe de laboratorio. */
    static final class Result {
        private final String name;
        private final String value;
        private final String reference;

        Result(String name, String value, String reference) {
            this.name = name;
            this.value = value;
            this.reference = reference;
        }

        String getName() { return name; }
        String getValue() { return value; }
        String getReference() { return reference; }
    }

    private DemoDocuments() {}

    static byte[] laboratory(String patient, String date, List<Result> results, String conclusion) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            PDFont regular = pdfFont(doc, "NotoSans-Regular.ttf");
            PDFont bold = pdfFont(doc, "NotoSans-Bold.ttf");
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            try (PDPageContentStream out = new PDPageContentStream(doc, page)) {
                out.setNonStrokingColor(TEAL);
                out.addRect(48, 803, 499, 4);
                out.fill();
                text(out, bold, 20, TEAL, 48, 762, "INFORME DE LABORATORIO");
                text(out, bold, 14, INK, 48, 732, patient);
                text(out, regular, 10, GRAY, 48, 714, "Fecha de extracción: " + date);
                float y = 676;
                text(out, bold, 10, GRAY, 48, y, "Determinación");
                text(out, bold, 10, GRAY, 250, y, "Resultado");
                text(out, bold, 10, GRAY, 390, y, "Valores de referencia");
                for (Result result : results) {
                    out.setStrokingColor(LINE);
                    out.moveTo(48, y - 8);
                    out.lineTo(547, y - 8);
                    out.stroke();
                    y -= 26;
                    text(out, regular, 11, INK, 48, y, result.getName());
                    text(out, bold, 11, INK, 250, y, result.getValue());
                    text(out, regular, 10, GRAY, 390, y, result.getReference());
                }
                text(out, bold, 12, TEAL, 48, y - 44, "Conclusión");
                text(out, regular, 11, INK, 48, y - 64, conclusion);
                text(out, regular, 8, GRAY, 48, 28, "Hospital AR  |  Datos ficticios con fines académicos");
            }
            doc.getDocumentInformation().setTitle("Informe de laboratorio - " + patient);
            doc.save(bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el laboratorio", e);
        }
    }

    static byte[] electrocardiogram(String patient, String date, int beatsPerMinute, boolean irregular) {
        int width = 1400;
        int height = 620;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
            for (int step = 0; step < width; step += 10) {
                g.setColor(step % 50 == 0 ? new Color(240, 178, 178) : new Color(250, 226, 226));
                g.drawLine(step, 110, step, 560);
                if (110 + step <= 560) g.drawLine(0, 110 + step, width, 110 + step);
            }
            g.setColor(INK);
            g.setFont(awtFont("NotoSans-Bold.ttf", 30));
            g.drawString("Electrocardiograma · Derivación DII", 32, 48);
            g.setColor(GRAY);
            g.setFont(awtFont("NotoSans-Regular.ttf", 22));
            g.drawString(patient + "   |   " + date + "   |   " + beatsPerMinute + " lpm", 32, 86);
            g.drawString("25 mm/s · 10 mm/mV   |   Datos ficticios con fines académicos", 32, 598);
            g.setColor(INK);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(trace(width, 60.0 / beatsPerMinute * 250, irregular));
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el electrocardiograma", e);
        } finally {
            g.dispose();
        }
    }

    /** 250 px equivalen a un segundo; el trazado irregular no tiene onda P y alterna los intervalos. */
    private static Path2D trace(int width, double interval, boolean irregular) {
        double[] variation = irregular ? new double[] {0.78, 1.24, 0.92, 1.31, 0.75} : new double[] {1};
        List<Double> beats = new ArrayList<>();
        for (double beat = 70; beat < width + interval; beat += interval * variation[beats.size() % variation.length]) {
            beats.add(beat);
        }
        Path2D path = new Path2D.Double();
        for (int x = 0; x < width; x++) {
            double y = 0;
            for (double beat : beats) {
                double t = x - beat;
                y += 135 * wave(t, 0, 4) - 22 * wave(t, -10, 4) - 34 * wave(t, 11, 4) + 34 * wave(t, 62, 14);
                if (!irregular) y += 18 * wave(t, -38, 9);
            }
            if (x == 0) path.moveTo(x, 360 - y);
            else path.lineTo(x, 360 - y);
        }
        return path;
    }

    private static double wave(double t, double center, double spread) {
        return Math.exp(-Math.pow((t - center) / spread, 2) / 2);
    }

    private static void text(PDPageContentStream out, PDFont font, float size, Color color, float x, float y,
                             String value) throws IOException {
        out.beginText();
        out.setFont(font, size);
        out.setNonStrokingColor(color);
        out.newLineAtOffset(x, y);
        out.showText(value);
        out.endText();
    }

    private static PDFont pdfFont(PDDocument doc, String name) throws IOException {
        try (InputStream stream = resource(name)) {
            return PDType0Font.load(doc, stream);
        }
    }

    private static Font awtFont(String name, float size) throws IOException {
        try (InputStream stream = resource(name)) {
            return Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(size);
        } catch (FontFormatException e) {
            throw new IOException("Fuente inválida", e);
        }
    }

    private static InputStream resource(String name) throws IOException {
        InputStream stream = DemoDocuments.class.getResourceAsStream("/fonts/" + name);
        if (stream == null) throw new IOException("Falta la fuente " + name);
        return stream;
    }
}
