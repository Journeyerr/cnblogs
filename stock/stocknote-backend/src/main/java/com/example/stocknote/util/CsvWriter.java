package com.example.stocknote.util;

import javax.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class CsvWriter {
    private CsvWriter() {}

    public static void write(HttpServletResponse response, String fileName,
                             String[] headers, java.util.List<String[]> rows) throws IOException {
        response.setContentType(MediaType.parseMediaType("text/csv;charset=UTF-8").toString());
        response.setHeader("Content-Disposition",
                "attachment; filename*=UTF-8''" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        OutputStream os = response.getOutputStream();
        os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
            pw.println(String.join(",", escape(headers)));
            for (String[] row : rows) pw.println(String.join(",", escape(row)));
        }
    }

    private static String[] escape(String[] values) {
        String[] out = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            String v = values[i] == null ? "" : values[i];
            out[i] = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return out;
    }
}
