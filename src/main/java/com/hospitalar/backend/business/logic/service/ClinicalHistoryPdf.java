package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.logic.dto.ClinicalHistoryEntryDTO;
import com.hospitalar.backend.business.logic.dto.PatientDocumentDTO;
import com.hospitalar.backend.business.logic.dto.PatientRecordDTO;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Component;
import java.awt.Color;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

@Component
public class ClinicalHistoryPdf {
    private static final Color INK=new Color(18,43,57),TEAL=new Color(14,115,110),GRAY=new Color(87,106,117);
    public byte[] create(PatientRecordDTO record) {
        try(PDDocument doc=new PDDocument(); ByteArrayOutputStream bytes=new ByteArrayOutputStream()) {
            try(Layout layout=new Layout(doc)) {
                layout.heading("HISTORIA CLÍNICA",21);
                layout.paragraph(record.getDisplayName(),16,INK,true);
                layout.paragraph("Documento: "+record.getFictionalDocument()+"   |   Nacimiento: "+record.getBirthDate()+"   |   Sexo: "+record.getSex(),10,GRAY,false);
                layout.paragraph("Emitida: "+date(Instant.now())+"   |   Actualización clínica: "+date(record.getClinicalUpdatedAt()),9,GRAY,false);
                layout.heading("Motivo de internación",13); layout.body(record.getAdmissionReason());
                layout.list("Patologías de base",record.getBaseConditions());
                layout.heading("Signos vitales",13);
                Map<String,String> names=new LinkedHashMap<>();
                names.put("heartRate","Frecuencia cardíaca"); names.put("bloodPressure","Presión arterial");
                names.put("temperature","Temperatura"); names.put("oxygenSaturation","Saturación de oxígeno");
                names.put("respiratoryRate","Frecuencia respiratoria");
                for(Map.Entry<String,String> field:names.entrySet()) layout.body(field.getValue()+": "+record.getVitalSigns().getOrDefault(field.getKey(),"Sin registro"));
                layout.list("Evolución diaria",record.getDailyEvolution());
                layout.list("Tratamiento actual",record.getCurrentTreatment());
                layout.list("Indicaciones",record.getIndications());
                layout.list("Estudios positivos",record.getPositiveStudies());
                if(!record.getEntries().isEmpty()) layout.room(130);
                layout.heading("Registro de historia clínica",15);
                if(record.getEntries().isEmpty()) layout.body("Sin entradas adicionales registradas.");
                for(ClinicalHistoryEntryDTO e:record.getEntries()) {
                    layout.heading(e.getTitle(),12);
                    layout.paragraph(date(e.getOccurredAt())+"  |  "+e.getAuthorName(),9,GRAY,false);
                    layout.body(e.getBody());
                }
                layout.heading("Archivos asociados",15);
                if(record.getDocuments().isEmpty()) layout.body("Sin archivos adjuntos.");
                for(PatientDocumentDTO d:record.getDocuments()) {
                    layout.paragraph(d.getFileName()+" - "+category(d.getCategory().name())+" - "+date(d.getCreatedAt()),10,INK,true);
                    if(!d.getDescription().isBlank()) layout.body(d.getDescription());
                }
                layout.paragraph("Los archivos adjuntos se consultan desde la ficha del paciente; su contenido no se incorpora a este resumen.",9,GRAY,false);
            }
            PDFont footer=loadFont(doc,"NotoSans-Regular.ttf");
            for(int i=0;i<doc.getNumberOfPages();i++) {
                try(PDPageContentStream stream=new PDPageContentStream(doc,doc.getPage(i),PDPageContentStream.AppendMode.APPEND,true,true)) {
                    stream.setStrokingColor(new Color(212,224,228)); stream.moveTo(48,42); stream.lineTo(547,42); stream.stroke();
                    stream.beginText(); stream.setFont(footer,8); stream.setNonStrokingColor(GRAY); stream.newLineAtOffset(48,28);
                    stream.showText("Hospital AR  |  Historia clínica  |  Página "+(i+1)+" de "+doc.getNumberOfPages()); stream.endText();
                }
            }
            doc.getDocumentInformation().setTitle("Historia clínica - "+record.getDisplayName());
            doc.save(bytes); return bytes.toByteArray();
        } catch(IOException ex) { throw new IllegalStateException("No se pudo generar el PDF",ex); }
    }
    private static InputStream font(String name) throws IOException {
        InputStream stream=ClinicalHistoryPdf.class.getResourceAsStream("/fonts/"+name);
        if(stream==null) throw new IOException("Missing PDF font");
        return stream;
    }
    private static PDFont loadFont(PDDocument doc,String name) throws IOException {
        try(InputStream stream=font(name)) { return PDType0Font.load(doc,stream); }
    }
    private static String date(Instant value) { return value==null ? "Sin registro" :
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Argentina/Buenos_Aires")).format(value); }
    private static String category(String c) { return switch(c) { case "STUDY" -> "Estudio"; case "CLINICAL_HISTORY" -> "Historia clínica"; default -> "Otro"; }; }

    private static class Layout implements AutoCloseable {
        private final PDDocument doc;
        private final PDFont regular,bold;
        private PDPageContentStream stream;
        private float y;
        Layout(PDDocument doc) throws IOException {
            this.doc=doc; regular=loadFont(doc,"NotoSans-Regular.ttf"); bold=loadFont(doc,"NotoSans-Bold.ttf");
            page();
        }
        private void page() throws IOException {
            if(stream!=null) stream.close();
            PDPage page=new PDPage(PDRectangle.A4); doc.addPage(page); stream=new PDPageContentStream(doc,page); y=784;
            stream.setNonStrokingColor(TEAL); stream.addRect(48,803,499,4); stream.fill();
        }
        private void room(float height) throws IOException { if(y-height<62) page(); }
        void heading(String text,float size) throws IOException { room(size*2+24); y-=12; paragraph(text,size,TEAL,true); y-=3; }
        void body(String text) throws IOException { paragraph(text==null || text.isBlank() ? "Sin registro." : text,10.5f,INK,false); }
        void list(String heading,List<String> values) throws IOException {
            heading(heading,13);
            if(values.isEmpty()) body("Sin datos registrados."); else for(String value:values) body("• "+value);
        }
        void paragraph(String text,float size,Color color,boolean strong) throws IOException {
            PDFont font=strong ? bold : regular;
            // Keep Unicode supported by the embedded font; replace unsupported glyphs without crashing the export.
            StringBuilder safe=new StringBuilder();
            text.replace('\t',' ').codePoints().forEach(cp -> {
                if(cp=='\n' || cp=='\r') { safe.appendCodePoint(cp); return; }
                try { font.encode(new String(Character.toChars(cp))); safe.appendCodePoint(cp); }
                catch(Exception ex) { safe.append('?'); }
            });
            for(String paragraph:safe.toString().split("\\R",-1)) {
                if(paragraph.isEmpty()) { room(size*1.5f); y-=size*1.5f; continue; }
                StringBuilder line=new StringBuilder();
                for(String word:paragraph.split("\\s+")) {
                    String candidate=line.isEmpty() ? word : line+" "+word;
                    if(!line.isEmpty() && font.getStringWidth(candidate)/1000*size>499) {
                        line(line.toString(),font,size,color); line.setLength(0);
                    }
                    if(!line.isEmpty()) line.append(' ');
                    for(int cp:word.codePoints().toArray()) {
                        String next=new String(Character.toChars(cp));
                        if(!line.isEmpty() && font.getStringWidth(line.toString()+next)/1000*size>499) {
                            line(line.toString(),font,size,color); line.setLength(0);
                        }
                        line.append(next);
                    }
                }
                if(!line.isEmpty()) line(line.toString(),font,size,color);
            }
            y-=6;
        }
        private void line(String value,PDFont font,float size,Color color) throws IOException {
            room(size*1.5f); stream.beginText(); stream.setFont(font,size); stream.setNonStrokingColor(color);
            stream.newLineAtOffset(48,y); stream.showText(value); stream.endText(); y-=size*1.5f;
        }
        @Override public void close() throws IOException { if(stream!=null) stream.close(); }
    }
}
