package com.diana.Chat.PSP.client;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Clase que gestiona la caché local de usuarios con los que se ha chateado,
 * guardando su nick, IP y puerto en un fichero de texto en el directorio personal.
 * @author Diana Duta
 */
public class CacheManager {

    //-----------------------------------------------
    // CONSTANTES
    //-----------------------------------------------

    // Ruta al archivo de caché: ~/.chatapp_cache
    private static final Path CACHE_FILE = Paths.get(System.getProperty("user.home"), ".chatapp_cache");
    
    // Monitor para proteger acceso concurrente a la caché
    private static final Object cacheLock = new Object();
    //-----------------------------------------------
    // MÉTODOS PÚBLICOS
    //-----------------------------------------------

    /**
     * Carga la caché desde el archivo y devuelve una lista de arrays
     * de tres Strings: {nick, ip, puerto}.
     * @return Lista de registros de caché
     */
    public static List<String[]> load() {
        synchronized (cacheLock) {
            
        
            List<String[]> list = new ArrayList<>();

            // Si existe el archivo de caché:
            if (Files.exists(CACHE_FILE)) {
                try (BufferedReader r = Files.newBufferedReader(CACHE_FILE)) {
                    String line;

                    // Lee línea por línea
                    while ((line = r.readLine()) != null) {
                        String[] parts = line.split("\\|"); // separa por "|"
                        if (parts.length == 3) {
                            list.add(parts); // agrega solo si tiene nick, ip y puerto
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            return list;
        }    
    }

    /**
     * Añade una entrada a la caché (si no está ya) y guarda el archivo actualizado.
     * @param nick Nombre del usuario
     * @param ip Dirección IP del servidor
     * @param port Puerto del servidor
     */
    public static void addAndSave(String nick, String ip, int port) {
        synchronized (cacheLock) {
            List<String[]> list = load(); // carga la caché actual

            // Clave para comprobar duplicados
            String key = nick + "|" + ip + "|" + port;

            // Verifica si ya existe esa entrada
            boolean exists = list.stream()
                .anyMatch(arr -> (arr[0] + "|" + arr[1] + "|" + arr[2]).equals(key));

            // Si no existe, la añade y guarda
            if (!exists) {
                list.add(new String[]{nick, ip, String.valueOf(port)});
                save(list); // guarda la lista actualizada
            }
        }
    }

    //-----------------------------------------------
    // MÉTODOS PRIVADOS
    //-----------------------------------------------

    /**
     * Guarda la lista completa de registros de caché en el archivo.
     * @param list Lista de registros a guardar
     */
    private static void save(List<String[]> list) {
        try (BufferedWriter w = Files.newBufferedWriter(CACHE_FILE)) {
            for (String[] arr : list) {
                w.write(arr[0] + "|" + arr[1] + "|" + arr[2]); // escribe línea
                w.newLine(); // salta de línea
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
