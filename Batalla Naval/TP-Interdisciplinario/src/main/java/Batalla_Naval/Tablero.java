package Batalla_Naval;

import java.util.ArrayList;

public class Tablero {

    public static final int TAMANIO = 10;

    private ArrayList<ArrayList<Celda>> tablero;
    private ArrayList<Barco> barcos;

    // Constructor
    public Tablero() {

        tablero = new ArrayList<>();
        barcos = new ArrayList<>();

        inicializarTablero();

    }

    
    public void inicializarTablero() {

        tablero.clear();
        barcos.clear();

        for (int fila = 0; fila < TAMANIO; fila++) {

            ArrayList<Celda> nuevaFila = new ArrayList<>();

            for (int col = 0; col < TAMANIO; col++) {

                nuevaFila.add(new Celda());

            }

            tablero.add(nuevaFila);

        }

    }

    
    public boolean colocarBarco(
            String nombre,
            int fila,
            int col,
            int longitud,
            boolean horizontal) {

        if (nombre == null || nombre.trim().isEmpty()
                || longitud <= 0 || longitud > TAMANIO) {

            return false;

        }


        for (Barco barco : barcos) {

            if (barco.getNombre().equalsIgnoreCase(nombre)) {
                return false;
            }

        }


        if (!posicionValida(fila, col)) {
            return false;
        }


        if (horizontal) {

            if (col + longitud > TAMANIO) {
                return false;
            }

        } else {

            if (fila + longitud > TAMANIO) {
                return false;
            }

        }


        for (int i = 0; i < longitud; i++) {

            int nuevaFila = fila;
            int nuevaCol = col;

            if (horizontal) {
                nuevaCol = col + i;
            } else {
                nuevaFila = fila + i;
            }

            if (tablero.get(nuevaFila).get(nuevaCol).getTipo()
                    != TipoCelda.AGUA) {

                return false;

            }

        }


        Barco nuevoBarco = new Barco(nombre, longitud);


        for (int i = 0; i < longitud; i++) {

            int nuevaFila = fila;
            int nuevaCol = col;

            if (horizontal) {
                nuevaCol = col + i;
            } else {
                nuevaFila = fila + i;
            }

            Celda celda = tablero.get(nuevaFila).get(nuevaCol);

            celda.setTipo(TipoCelda.BARCO);
            celda.setNombreBarco(nombre);

        }


        barcos.add(nuevoBarco);

        return true;

    }


    private boolean posicionValida(int fila, int col) {

        return fila >= 0 && fila < TAMANIO
                && col >= 0 && col < TAMANIO;

    }


    public String disparar(int fila, int col) {

        if (!posicionValida(fila, col)) {

            return "Posicion fuera del tablero.";

        }

        Celda celda = tablero.get(fila).get(col);


        if (celda.isDisparada()) {

            return "Ya disparaste en esta posicion.";

        }

        celda.setDisparada(true);


        if (celda.getTipo() == TipoCelda.AGUA) {

            celda.setTipo(TipoCelda.FALLO);

            return "Agua.";

        }


        if (celda.getTipo() == TipoCelda.BARCO) {

            celda.setTipo(TipoCelda.IMPACTO);

            for (Barco barco : barcos) {

                if (barco.getNombre().equals(celda.getNombreBarco())) {

                    barco.recibirImpacto();

                    if (barco.estaHundido()) {

                        return "¡HUNDIDO! " + barco.getNombre();

                    }

                    return "¡IMPACTO!";

                }

            }

        }

        return "Error al procesar el disparo.";

    }


    public boolean todosLosBarcosCaidos() {

        if (barcos.isEmpty()) {
            return false;
        }

        for (Barco barco : barcos) {

            if (!barco.estaHundido()) {
                return false;
            }

        }

        return true;

    }


    public boolean verificarVictoria() {

        if (todosLosBarcosCaidos()) {

            System.out.println("¡VICTORIA!");

            return true;

        }

        return false;

    }


    public boolean verificarDerrota() {

        if (todosLosBarcosCaidos()) {

            System.out.println(
                    "¡DERROTA! Todos tus barcos fueron hundidos."
            );

            return true;

        }

        return false;

    }

    public void mostrarTablero(boolean ocultarBarcos) {

        final String RESET = "\u001B[0m";
        final String AZUL = "\u001B[34m";
        final String AMARILLO = "\u001B[33m";
        final String ROJO = "\u001B[31m";
        final String BLANCO = "\u001B[37m";

        System.out.println();

        System.out.print(" ");

        for (int col = 1; col <= TAMANIO; col++) {

            System.out.printf("%3d", col);

        }

        System.out.println();

        for (int fila = 0; fila < TAMANIO; fila++) {

            System.out.printf("%3d ", fila + 1);

            for (int col = 0; col < TAMANIO; col++) {

                Celda celda = tablero.get(fila).get(col);

                String simbolo;
                String color;

                switch (celda.getTipo()) {

                    case AGUA:

                        simbolo = "~";
                        color = AZUL;
                        break;

                    case BARCO:

                        if (ocultarBarcos) {

                            simbolo = "~";
                            color = AZUL;

                        } else {

                            simbolo = "B";
                            color = AMARILLO;

                        }

                        break;

                    case IMPACTO:

                        simbolo = "X";
                        color = ROJO;
                        break;

                    case FALLO:

                        simbolo = "O";
                        color = BLANCO;
                        break;

                    default:

                        simbolo = "?";
                        color = RESET;

                }

                System.out.print(
                    color + String.format("%3s", simbolo) + RESET
                );

            }

            System.out.println();

        }

        System.out.println();

    }


    public void mostrarBarcos() {

        System.out.println("\n--- ESTADO DE LOS BARCOS ---");

        for (Barco barco : barcos) {

            String estado;

            if (barco.estaHundido()) {
                estado = "HUNDIDO";
            } else {
                estado = "ACTIVO";
            }

            System.out.println(
                    "Nombre: " + barco.getNombre()
                    + " | Longitud: " + barco.getLongitud()
                    + " | Impactos: " + barco.getImpactos()
                    + " | Estado: " + estado
            );

        }

    }


    public int getCantidadBarcos() {

        return barcos.size();

    }

}

