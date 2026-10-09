package tp6;

import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class Servidor {
    private static final int PUERTO = 12345;
    private static final String CLAVE_SECRETA = "ClaveSecreta1234"; 
    
    private static final String[] PRODUCTOS = {"Laptop", "Smartphone", "Auriculares", "Monitor"};
    private static final int[] CANTIDADES = {15, 30, 50, 10};
    private static final ArrayList<String> historialChat = new ArrayList<>();

    // Códigos de colores ANSI
    private static final String RESET = "\u001B[0m";
    private static final String VERDE = "\u001B[32m";
    private static final String AZUL = "\u001B[34m";
    private static final String ROJO = "\u001B[31m";
    private static final String AMARILLO = "\u001B[33m";

    public static void main(String[] args) {
        log(VERDE, "SISTEMA", "Iniciando el servidor TCP en modo espera activa...");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            log(VERDE, "STATUS", "Servidor listo y escuchando en el puerto " + PUERTO);

            while (true) {
                log(AMARILLO, "ESPERA", "Esperando una nueva conexión de cliente...");
                
                try (Socket socketCliente = serverSocket.accept();
                     DataInputStream entrada = new DataInputStream(socketCliente.getInputStream());
                     DataOutputStream salida = new DataOutputStream(socketCliente.getOutputStream())) {

                    log(VERDE, "CONEXIÓN", "Cliente conectado desde: " + socketCliente.getRemoteSocketAddress());
                    boolean clienteConectado = true;
                    boolean autenticado = false;
                    historialChat.clear();

                    while (clienteConectado) {
                        try {
                            String tipoMensaje = entrada.readUTF();
                            
                            if (tipoMensaje.equals("ARCHIVO")) {
                                String nombreArchivo = entrada.readUTF();
                                long tamano = entrada.readLong();
                                log(AMARILLO, "TRANSFERENCIA", "Recibiendo archivo: " + nombreArchivo + " (" + tamano + " bytes)");
                                
                                File archivoDestino = new File("recibido_" + nombreArchivo);
                                try (FileOutputStream fos = new FileOutputStream(archivoDestino)) {
                                    byte[] buffer = new byte[4096];
                                    int leidos;
                                    long totalLeidos = 0;
                                    while (totalLeidos < tamano && (leidos = entrada.read(buffer, 0, (int)Math.min(buffer.length, tamano - totalLeidos))) != -1) {
                                        fos.write(buffer, 0, leidos);
                                        totalLeidos += leidos;
                                    }
                                }
                                log(VERDE, "ÉXITO", "Archivo guardado en: " + archivoDestino.getAbsolutePath());
                                
                                String respuestaText = "Comprobante recibido con éxito en el servidor.";
                                salida.writeUTF(encriptar(respuestaText));
                                continue;
                            }

                            String msgEncriptado = tipoMensaje; 
                            String msgDesencriptado = desencriptar(msgEncriptado);
                            log(AZUL, "RECIBIDO", "Cliente dice (Cifrado): " + msgEncriptado);
                            log(AZUL, "DESCIFRADO", "Cliente dice (Claro)  : " + msgDesencriptado);
                            
                            historialChat.add("Cliente: " + msgDesencriptado);
                            String respuestaChatbot = "";

                            if (msgDesencriptado.equalsIgnoreCase("salir")) {
                                respuestaChatbot = "Conexión finalizada. ¡Gracias por usar nuestro soporte!";
                                clienteConectado = false;
                            } else if (msgDesencriptado.equalsIgnoreCase("autenticar")) {
                                autenticado = true;
                                respuestaChatbot = "Autenticación exitosa. Ahora puede realizar consultas operativas.";
                            } else if (msgDesencriptado.equalsIgnoreCase("ayuda") || msgDesencriptado.toLowerCase().contains("hola")) {
                                respuestaChatbot = "Menú de Soporte: 1. Estado de Envío | 2. Devoluciones | 3. Reclamos. Por favor, introduzca un comando válido.";
                            } else if (msgDesencriptado.toLowerCase().startsWith("ver stock de ")) {
                                if (!autenticado) {
                                    respuestaChatbot = "ERROR: Debe ejecutar primero el comando 'autenticar'.";
                                } else {
                                    String prodBuscado = msgDesencriptado.substring(13).trim();
                                    int stockEncontrado = -1;
                                    for (int i = 0; i < PRODUCTOS.length; i++) {
                                        if (PRODUCTOS[i].equalsIgnoreCase(prodBuscado)) {
                                            stockEncontrado = CANTIDADES[i];
                                            break;
                                        }
                                    }
                                    if (stockEncontrado != -1) {
                                        respuestaChatbot = "El stock actual de '" + prodBuscado + "' es de " + stockEncontrado + " unidades.";
                                    } else {
                                        respuestaChatbot = "El producto '" + prodBuscado + "' no existe en el catálogo.";
                                    }
                                }
                            } else if (msgDesencriptado.equalsIgnoreCase("ver historial de chat")) {
                                StringBuilder sb = new StringBuilder("--- HISTORIAL DE SESIÓN ---\n");
                                for (String h : historialChat) {
                                    sb.append("\t").append(h).append("\n");
                                }
                                respuestaChatbot = sb.toString();
                            } else {
                                respuestaChatbot = "Comando no reconocido. Escriba 'ayuda' para desplegar el menú guiado.";
                            }

                            historialChat.add("Servidor: " + respuestaChatbot);
                            String respuestaEncriptada = encriptar(respuestaChatbot);
                            
                            log(VERDE, "ENVIANDO", "Respuesta Claro  : " + respuestaChatbot);
                            log(VERDE, "ENVIANDO", "Respuesta Cifrada: " + respuestaEncriptada);
                            
                            salida.writeUTF(respuestaEncriptada);
                            System.out.println("----------------------------------------------------------------------------");

                        } catch (EOFException e) {
                            log(ROJO, "DESCONEXIÓN", "El cliente cerró la conexión abruptamente.");
                            clienteConectado = false;
                        }
                    }
                    log(AMARILLO, "INFO", "Cerrando streams y socket de forma correcta.");
                } catch (Exception e) {
                    log(ROJO, "ERROR", "Error procesando al cliente: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            log(ROJO, "GRAVE", "Error en el ServerSocket: " + e.getMessage());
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
