/* AURA v1.0 - Cripto.java
 *  este motor tiene la tabla de variables, revisión de cada instrucción y ejecución del programa que armo el parser
 * además, tiene la lógica real de cifrado, descifrado, codificacion y
 *      hashes. Solo usa librerias nativas de Java (javax.crypto y java.security).
 *
 * grammar.jj revisa la sintaxis y arma una lista de Instruccion, si no hubo errores lexicos ni sintacticos, main llama a este programa
 * ademas, este archivo tiene dos clases que usa la gramatica: Dato (lo q regresa Valor) e Instruccion (bloque o comando)
 */

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class Cripto
{
    private static final SecureRandom azar = new SecureRandom();

    /* tabla de simbolos*/
    private final Map<String, String> variables = new HashMap<>();
    private final File carpeta;   // carpeta del archivo .aura (ahi se guardan los archivos)

    public Cripto() { this(null); }
    public Cripto(File carpeta) { this.carpeta = carpeta; }

    /* error que ocurre al ejecutar una instruccion (variable sin valor, clave incorrecta...) */
    static class ErrorEjecucion extends Exception
    {
        int linea;
        ErrorEjecucion(int linea, String mensaje) { super(mensaje); this.linea = linea; }
    }

    public boolean ejecutar(List<Instruccion> programa)
    {
        for (Instruccion ins : programa)
        {
            try { ejecutarUna(ins); }
            catch (ErrorEjecucion e)
            {
                System.out.println("\nError de ejecucion en linea " + e.linea + ": " + e.getMessage());
                System.out.println("La ejecucion se detuvo en la linea " + e.linea);
                return false;
            }
        }
        return true;
    }

    private void ejecutarUna(Instruccion ins) throws ErrorEjecucion
    {
        String inicio = "Linea " + ins.linea + ", ";
        pedirCampos(ins);
        try
        {
            switch (ins.tipo)
            {
                case Instruccion.CIFRAR:
                    guardarVariable(ins, cifrar(ins.algoritmo, valor(ins.entrada), valor(ins.clave)));
                    break;
                case Instruccion.DESCIFRAR:
                    guardarVariable(ins, descifrar(ins.algoritmo, valor(ins.entrada), valor(ins.clave)));
                    break;
                case Instruccion.CODIFICAR:
                    guardarVariable(ins, codificarBase64(valor(ins.entrada)));
                    break;
                case Instruccion.DECODIFICAR:
                    guardarVariable(ins, decodificarBase64(valor(ins.entrada)));
                    break;
                case Instruccion.HUELLA:
                    guardarVariable(ins, huella(ins.algoritmo, valor(ins.entrada)));
                    break;

                case Instruccion.IDENTIFICAR:
                    System.out.println(inicio + "identificar " + nombre(ins.entrada) + ": " + identificar(valor(ins.entrada)));
                    break;

                case Instruccion.PROBAR:
                    String texto = valor(ins.entrada);
                    System.out.println(inicio + "probar cesar " + nombre(ins.entrada) + ", 25 desplazamientos:");
                    for (int d = 1; d <= 25; d++)
                        System.out.println("    Desplazamiento " + d + ": " + cesar(texto, -d));
                    break;

                case Instruccion.IMPRIMIR:
                    System.out.println(inicio + "imprimir " + nombre(ins.entrada) + ":");
                    System.out.println("    " + valor(ins.entrada));
                    break;

                case Instruccion.GUARDAR:
                    guardarArchivo(ins);
                    break;
            }
        }
        catch (CriptoException e)
        {
            throw new ErrorEjecucion(ins.linea, "no se pudo " + Instruccion.NOMBRE[ins.tipo] + ": " + e.getMessage());
        }
    }

    /* revisa que el bloque tenga los campos que necesita para poder ejecutarse */
    private void pedirCampos(Instruccion ins) throws ErrorEjecucion
    {
        String bloque = "al bloque " + Instruccion.NOMBRE[ins.tipo] + " le falta ";
        boolean bloqueConSalida = ins.tipo <= Instruccion.HUELLA;            // cifrar 
        boolean conClave = ins.tipo == Instruccion.CIFRAR || ins.tipo == Instruccion.DESCIFRAR;
        if (ins.entrada == null) throw new ErrorEjecucion(ins.linea, bloque + "el texto (texto, m o c)");
        if (conClave && ins.clave == null) throw new ErrorEjecucion(ins.linea, bloque + "la clave (clave o k)");
        if (bloqueConSalida && ins.salida == null) throw new ErrorEjecucion(ins.linea, bloque + "el resultado (resultado, c o m)");
    }

    private String valor(Dato d) throws ErrorEjecucion
    {
        if (d.tipo != Dato.VARIABLE) return d.texto;
        String v = variables.get(d.texto);
        if (v == null) throw new ErrorEjecucion(d.linea, "la variable '" + d.texto + "' no tiene valor");
        return v;
    }

    /* como se menciona un Dato en los mensajes, el nombre de la variable o el texto */
    private static String nombre(Dato d)
    {
        return (d.tipo == Dato.CADENA) ? "'" + d.texto + "'" : d.texto;
    }

    private void guardarVariable(Instruccion ins, String resultado)
    {
        variables.put(ins.salida, resultado);
        System.out.println("Linea " + ins.linea + ", " + Instruccion.NOMBRE[ins.tipo] + " " + ins.algoritmo
                           + ": resultado guardado en " + ins.salida);
    }

    private void guardarArchivo(Instruccion ins) throws ErrorEjecucion
    {
        String contenido = valor(ins.entrada);
        String nombre;
        if (ins.archivo == null)
            nombre = (ins.entrada.tipo == Dato.VARIABLE) ? ins.entrada.texto + ".txt" : "salida.txt";
        else if (ins.archivo.tipo == Dato.VARIABLE && !variables.containsKey(ins.archivo.texto))
            nombre = ins.archivo.texto;   // guardar x en archivo nombre
        else
            nombre = valor(ins.archivo);

        File f = new File(nombre);
        if (!f.isAbsolute() && carpeta != null) f = new File(carpeta, nombre);
        try
        {
            Files.write(f.toPath(), contenido.getBytes(StandardCharsets.UTF_8));
            System.out.println("Linea " + ins.linea + ", guardar " + nombre(ins.entrada) + ": se guardo en " + f.getAbsolutePath());
        }
        catch (Exception e)
        {
            throw new ErrorEjecucion(ins.linea, "no se pudo escribir el archivo " + nombre);
        }
    }

    public static class CriptoException extends Exception
    {
        public CriptoException(String mensaje) { super(mensaje); }
    }

    public static String cifrar(String algoritmo, String texto, String clave) throws CriptoException
    {
        switch (algoritmo)
        {
            case "aes128":   return aesCifrar(texto, clave, 128);
            case "aes256":   return aesCifrar(texto, clave, 256);
            case "chacha20": return chachaCifrar(texto, clave);
            case "cesar":    return cesar(texto, desplazamiento(clave));
            case "vigenere": return vigenere(texto, clave, true);
            case "xor":      return Base64.getEncoder().encodeToString(xor(bytes(texto), bytes(clave)));
            default: throw new CriptoException("el algoritmo " + algoritmo + " no existe");
        }
    }

    public static String descifrar(String algoritmo, String cifrado, String clave) throws CriptoException
    {
        switch (algoritmo)
        {
            case "aes128":   return aesDescifrar(cifrado, clave, 128);
            case "aes256":   return aesDescifrar(cifrado, clave, 256);
            case "chacha20": return chachaDescifrar(cifrado, clave);
            case "cesar":    return cesar(cifrado, -desplazamiento(clave));
            case "vigenere": return vigenere(cifrado, clave, false);
            case "xor":      return texto(xor(base64(cifrado), bytes(clave)));
            default: throw new CriptoException("el algoritmo " + algoritmo + " no existe");
        }
    }

    private static String aesCifrar(String texto, String clave, int bits) throws CriptoException
    {
        try
        {
            byte[] sal = aleatorio(16);
            byte[] iv  = aleatorio(12);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(derivarLlave(clave, sal, bits), "AES"), new GCMParameterSpec(128, iv));
            return Base64.getEncoder().encodeToString(unir(sal, iv, c.doFinal(bytes(texto))));
        }
        catch (GeneralSecurityException e) { throw new CriptoException("no se pudo cifrar con AES: " + e.getMessage()); }
    }

    private static String aesDescifrar(String cifrado, String clave, int bits) throws CriptoException
    {
        byte[] datos = base64(cifrado);
        if (datos.length < 16 + 12 + 16) throw new CriptoException("el texto cifrado esta incompleto");
        try
        {
            byte[] sal = parte(datos, 0, 16), iv = parte(datos, 16, 12), ct = parte(datos, 28, datos.length - 28);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(derivarLlave(clave, sal, bits), "AES"), new GCMParameterSpec(128, iv));
            return texto(c.doFinal(ct));
        }
        catch (AEADBadTagException e) { throw new CriptoException("la clave es incorrecta o el texto cifrado fue modificado"); }
        catch (GeneralSecurityException e) { throw new CriptoException("no se pudo descifrar con AES: " + e.getMessage()); }
    }

    private static String chachaCifrar(String texto, String clave) throws CriptoException
    {
        try
        {
            byte[] sal = aleatorio(16);
            byte[] nonce = aleatorio(12);
            Cipher c = Cipher.getInstance("ChaCha20-Poly1305");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(derivarLlave(clave, sal, 256), "ChaCha20"), new IvParameterSpec(nonce));
            return Base64.getEncoder().encodeToString(unir(sal, nonce, c.doFinal(bytes(texto))));
        }
        catch (GeneralSecurityException e) { throw new CriptoException("no se pudo cifrar con ChaCha20: " + e.getMessage()); }
    }

    private static String chachaDescifrar(String cifrado, String clave) throws CriptoException
    {
        byte[] datos = base64(cifrado);
        if (datos.length < 16 + 12 + 16) throw new CriptoException("el texto cifrado esta incompleto");
        try
        {
            byte[] sal = parte(datos, 0, 16), nonce = parte(datos, 16, 12), ct = parte(datos, 28, datos.length - 28);
            Cipher c = Cipher.getInstance("ChaCha20-Poly1305");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(derivarLlave(clave, sal, 256), "ChaCha20"), new IvParameterSpec(nonce));
            return texto(c.doFinal(ct));
        }
        catch (AEADBadTagException e) { throw new CriptoException("la clave es incorrecta o el texto cifrado fue modificado"); }
        catch (GeneralSecurityException e) { throw new CriptoException("no se pudo descifrar con ChaCha20: " + e.getMessage()); }
    }

    public static String cesar(String texto, int n)
    {
        int d = ((n % 26) + 26) % 26;
        StringBuilder sb = new StringBuilder();
        for (char ch : texto.toCharArray())
        {
            if (ch >= 'a' && ch <= 'z') sb.append((char) ('a' + (ch - 'a' + d) % 26));
            else if (ch >= 'A' && ch <= 'Z') sb.append((char) ('A' + (ch - 'A' + d) % 26));
            else sb.append(ch);
        }
        return sb.toString();
    }

    private static int desplazamiento(String clave) throws CriptoException
    {
        try { return Integer.parseInt(clave.trim()); }
        catch (NumberFormatException e) { throw new CriptoException("la clave de cesar debe ser un numero, por ejemplo k 3"); }
    }

    public static String vigenere(String texto, String clave, boolean cifrar) throws CriptoException
    {
        StringBuilder k = new StringBuilder();
        for (char ch : clave.toLowerCase().toCharArray()) if (ch >= 'a' && ch <= 'z') k.append(ch);
        if (k.length() == 0) throw new CriptoException("la clave de vigenere debe tener al menos una letra");

        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (char ch : texto.toCharArray())
        {
            boolean min = ch >= 'a' && ch <= 'z', may = ch >= 'A' && ch <= 'Z';
            if (!min && !may) { sb.append(ch); continue; }
            int d = k.charAt(i++ % k.length()) - 'a';
            if (!cifrar) d = 26 - d;
            char base = min ? 'a' : 'A';
            sb.append((char) (base + (ch - base + d) % 26));
        }
        return sb.toString();
    }

    private static byte[] xor(byte[] datos, byte[] clave) throws CriptoException
    {
        if (clave.length == 0) throw new CriptoException("la clave de xor no puede estar vacia");
        byte[] r = new byte[datos.length];
        for (int i = 0; i < datos.length; i++) r[i] = (byte) (datos[i] ^ clave[i % clave.length]);
        return r;
    }

    public static String codificarBase64(String texto)
    {
        return Base64.getEncoder().encodeToString(bytes(texto));
    }

    public static String decodificarBase64(String texto) throws CriptoException
    {
        return texto(base64(texto));
    }

    public static String huella(String algoritmo, String texto) throws CriptoException
    {
        String nombre;
        switch (algoritmo)
        {
            case "sha256": nombre = "SHA-256"; break;
            case "sha512": nombre = "SHA-512"; break;
            case "sha3":   nombre = "SHA3-256"; break;
            default: throw new CriptoException("el algoritmo de huella " + algoritmo + " no existe");
        }
        try
        {
            byte[] h = MessageDigest.getInstance(nombre).digest(bytes(texto));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        }
        catch (GeneralSecurityException e) { throw new CriptoException("no se pudo calcular " + nombre); }
    }

   
    public static String identificar(String dato)
    {
        String s = dato.trim();
        if (s.matches("[0-9a-fA-F]+"))
        {
            switch (s.length())
            {
                case 32:  return "parece una huella MD5 (32 caracteres hexadecimales)";
                case 40:  return "parece una huella SHA-1 (40 caracteres hexadecimales)";
                case 64:  return "parece una huella SHA-256 o SHA3-256 (64 caracteres hexadecimales)";
                case 128: return "parece una huella SHA-512 (128 caracteres hexadecimales)";
            }
        }
        if (s.length() % 4 == 0 && s.matches("[A-Za-z0-9+/]+={0,2}"))
        {
            try
            {
                byte[] d = Base64.getDecoder().decode(s);
                if (d.length >= 44) return "parece texto en Base64; por su tamano podria ser un cifrado AES o ChaCha20 de AURA";
                return "parece texto en Base64 (prueba con dcod base64)";
            }
            catch (IllegalArgumentException e) { /* no es base64 */ }
        }
        return "no se reconoce el formato";
    }

    private static byte[] derivarLlave(String clave, byte[] sal, int bits) throws GeneralSecurityException
    {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, 65536, bits);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }

    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    private static String texto(byte[] b) { return new String(b, StandardCharsets.UTF_8); }

    private static byte[] base64(String s) throws CriptoException
    {
        try { return Base64.getDecoder().decode(s.trim()); }
        catch (IllegalArgumentException e) { throw new CriptoException("el dato no esta en Base64 valido"); }
    }

    private static byte[] aleatorio(int n) { byte[] b = new byte[n]; azar.nextBytes(b); return b; }

    private static byte[] unir(byte[] a, byte[] b, byte[] c)
    {
        byte[] r = new byte[a.length + b.length + c.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        System.arraycopy(c, 0, r, a.length + b.length, c.length);
        return r;
    }

    private static byte[] parte(byte[] d, int desde, int n)
    {
        byte[] r = new byte[n];
        System.arraycopy(d, desde, r, 0, n);
        return r;
    }

    static class Dato
    {
        static final int CADENA = 0, NUMERO = 1, VARIABLE = 2;
        int tipo;
        String texto;   // la cadena sin comillas, el numero, o el nombre de la variable
        int linea;

        Dato(int tipo, String texto, int linea) { this.tipo = tipo; this.texto = texto; this.linea = linea; }
    }

    /* Una sentencia reconocida por el parser */
    static class Instruccion
    {
        static final int CIFRAR = 0, DESCIFRAR = 1, CODIFICAR = 2, DECODIFICAR = 3, HUELLA = 4,
                         IDENTIFICAR = 5, PROBAR = 6, IMPRIMIR = 7, GUARDAR = 8;
        static final String[] NOMBRE = { "cifrar", "descifrar", "codificar", "decodificar", "huella",
                                         "identificar", "probar", "imprimir", "guardar" };
        int tipo;
        String algoritmo;     // aes256, cesar, base64, sha256
        int linea;
        Dato entrada;         // texto / m (o c en descifrar y decodificar), o el valor de un comando
        Dato clave;           // clave / k
        String salida;        // resultado / c (o m en descifrar y decodificar) nombre de variable
        Dato archivo;         // guardar en archivo 

        Instruccion(int tipo, String algoritmo, int linea) { this.tipo = tipo; this.algoritmo = algoritmo; this.linea = linea; }

        static Instruccion comando(int tipo, Dato valor, int linea)
        {
            Instruccion i = new Instruccion(tipo, null, linea);
            i.entrada = valor;
            return i;
        }

        void ponerEntrada(Dato d, Token t)
        {
            entrada = d;
        }

        void ponerClave(Dato d, Token t)
        {
            clave = d;
        }

        void ponerSalida(Token campo, Token id)
        {
            salida = id.image;
        }
    }
}
