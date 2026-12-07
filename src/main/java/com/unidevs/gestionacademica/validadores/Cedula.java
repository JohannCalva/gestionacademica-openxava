package com.unidevs.gestionacademica.validadores;

/**
 * RV-02: cédula ecuatoriana de 10 dígitos.
 * - Provincia (dos primeros dígitos) entre 01 y 24.
 * - Tercer dígito menor que 6.
 * - Dígito verificador correcto según el algoritmo módulo 10.
 */
public final class Cedula {

    private Cedula() { }

    public static boolean esValida(String cedula) {
        if (cedula == null || !cedula.matches("\\d{10}")) return false;

        int provincia = Integer.parseInt(cedula.substring(0, 2));
        if (provincia < 1 || provincia > 24) return false;
        if (cedula.charAt(2) - '0' >= 6) return false;

        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int digito = cedula.charAt(i) - '0';
            int producto = digito * (i % 2 == 0 ? 2 : 1);   // coeficientes 2,1,2,1,...
            suma += producto > 9 ? producto - 9 : producto;
        }
        int verificador = (10 - suma % 10) % 10;
        return verificador == cedula.charAt(9) - '0';
    }
}
