package com.example.batallanaval.persistence;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee y escribe <b>archivos planos</b> (texto legible), línea por línea.
 * Se usa para guardar el nickname y la cantidad de barcos hundidos.
 */
public class PlainTextFileHandler {

    /**
     * Escribe las líneas en el archivo, reemplazando su contenido.
     *
     * @param lines líneas de texto
     * @param path  archivo destino
     * @throws IOException si no se puede escribir
     */
    public void writeLines(List<String> lines, Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    /**
     * Lee todas las líneas del archivo.
     *
     * @param path archivo a leer
     * @return las líneas, en orden
     * @throws IOException si el archivo no existe o no se puede leer
     */
    public List<String> readLines(Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }
}
