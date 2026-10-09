package tp6;

import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Scanner;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class Cliente {
    private static final String IP_SERVIDOR = "127.0.0.1"; 
    private static final int PUERTO = 12345;
    private static final String CLAVE_SECRETA = "ClaveSecreta1234";
    private static final ArrayList<String> historialLocal = new ArrayList<>();

    // Estilos de consola ANSI
    private static final String RESET = "\u001B[0m";
    private static final String VERDE = "\u001B[32m";
    private static final String AZUL = "\u001B[34m";
    private static final String ROJO = "\u001B[31m";
    private static final String AMARILLO = "\u001B[33m";

    public static void main(String[] args) {
        log(AMARILLO, "SISTEMA", "Intentando conectar al Servidor en " + IP_SERVIDOR + ":" + PUERTO);

        try (Socket socket = new Socket(IP_SERVIDOR, PUERTO);
             DataOutputStream salida = new DataOutputStream(socket.getOutputStream());
             DataInputStream entrada = new DataInputStream(socket.getInputStream());
             Scanner teclado = new Scanner(System.in)) {

            log(VERDE, "CONEXIÓN", "¡Conectado exitosamente al servidor remoto!");
            System.out.println("----------------------------------------------------------------------------");
            
            boolean continuar = true;

            while (continuar) {
                System.out.print("\nEscriba un comando o mensaje de texto: ");
                String comando = teclado.nextLine().trim();

                if (comando.isEmpty()) continue;

                historialLocal.add("Cliente: " + comando);

                if (comando.equalsIgnoreCase("subir comprobante")) {
                    System.out.print("Introduzca la ruta absoluta o relativa del archivo: ");
                    String rutaArchivo = teclado.nextLine().trim();
                    File archivo = new File(rutaArchivo);

                    if (!archivo.exists() || archivo.isDirectory()) {
                        log(ROJO, "ERROR", "El archivo especificado no existe.");
                        continue;
                    }

                    salida.writeUTF("ARCHIVO");
                    salida.writeUTF(archivo.getName());
                    salida.writeLong(archivo.length());

                    log(AMARILLO, "PROGRESO", "Subiendo archivo '" + archivo.getName() + "'...");
                    try (FileInputStream fis = new FileInputStream(archivo)) {
                        byte[] buffer = new byte[4096];
                        int leidos;
                        while ((leidos = fis.read(buffer)) != -1) {
                            salida.write(buffer, 0, leidos);
                        }
                    }
                    salida.flush();
                    log(VERDE, "SISTEMA", "Archivo enviado completamente. Esperando confirmación...");

                    String rtaCifrada = entrada.readUTF();
                    String rtaClaro = desencriptar(rtaCifrada);
                    historialLocal.add("Servidor: " + rtaClaro);
                    log(AZUL, "SERVIDOR", rtaClaro);
                    continue;
                }

                if (comando.equalsIgnoreCase("ver historial de chat")) {
                    log(AMARILLO, "HISTORIAL LOCAL", "Mostrando registros almacenados en el Cliente:");
                    for (String h : historialLocal) {
                        System.out.println("\t" + h);
                    }
                }

                String textoEncriptado = encriptar(comando);
                log(AZUL, "ENVIANDO", "Texto Claro  : " + comando);
                log(AZUL, "ENVIANDO", "Texto Cifrado: " + textoEncriptado);
                
                salida.writeUTF(textoEncriptado);
                salida.flush();

                String respuestaCifrada = entrada.readUTF();
                String respuestaDesencriptada = desencriptar(respuestaCifrada);
                
                historialLocal.add("Servidor: " + respuestaDesencriptada);

                log(VERDE, "RECIBIDO", "Respuesta Cifrada: " + respuestaCifrada);
                log(VERDE, "RESPUESTA", "Servidor dice    : \n" + respuestaDesencriptada);
                System.out.println("----------------------------------------------------------------------------");

                if (comando.equalsIgnoreCase("salir")) {
                    log(ROJO, "SISTEMA", "Cerrando recursos y saliendo.");
                    continuar = false;
                }
            }

        } catch (Exception e) {
            log(ROJO, "ERROR CLIENTE", "Ocurrió un error en la comunicación: " + e.getMessage());
        }
    }

    private static String encriptar(String datos) throws Exception {
        SecretKeySpec key = new SecretKeySpec(CLAVE_SECRETA.getBytes(), "AES");
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] valoresEncriptados = cipher.doFinal(datos.getBytes());
        return Base64.getEncoder().encodeToString(valoresEncriptados);
    }

    private static String desencriptar(String datosEncriptados) throws Exception {
        SecretKeySpec key = new SecretKeySpec(CLAVE_SECRETA.getBytes(), "AES");
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] datosDecodificados = Base64.getDecoder().decode(datosEncriptados);
        byte[] valoresDesencriptados = cipher.doFinal(datosDecodificados);
        return new String(valoresDesencriptados);
    }

    private static void log(String color, String evento, String msg) {
        System.out.printf("%s[%-15s]\t%s%s\n", color, evento, msg, RESET);
    }
}
