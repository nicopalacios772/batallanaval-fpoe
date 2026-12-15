package com.example.batallanaval.persistence;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Lee y escribe objetos en <b>archivos serializables</b> (binarios).
 * Se usa para guardar los tableros (dentro del objeto {@code Game}).
 */
public class SerializableFileHandler {

    /**
     * Escribe un objeto en un archivo, creando la carpeta si no existe.
     *
     * @param object objeto a guardar (él y todo lo que contiene deben ser {@link Serializable})
     * @param path   archivo destino
     * @throws IOException si no se puede escribir
     */
    public void write(Serializable object, Path path) throws IOException {
        createParentFolder(path);
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(path))) {
            out.writeObject(object);
        }
    }

    /**
     * Lee un objeto de un archivo.
     *
     * @param path archivo a leer
     * @return el objeto leído (hay que convertirlo al tipo esperado)
     * @throws IOException            si el archivo no existe o está dañado
     * @throws ClassNotFoundException si el archivo contiene una clase que ya no existe
     */
    public Object read(Path path) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(path))) {
            return in.readObject();
        }
    }

    private void createParentFolder(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }
}
