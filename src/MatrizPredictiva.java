/*
 * AURA v1.0 - Matriz predictiva LL(1)
 *
 * Calcula, a partir de la gramatica de Aura escrita en BNF (la misma del manual tecnico):
 *   - los conjuntos FIRST y FOLLOW de cada no terminal
 *   - la matriz predictiva M[A, a] y la revision de conflictos (si es LL(1))
 *   - la traza de un analisis LL(1) dirigido por la matriz, con una pila
 *
 * JavaCC no usa esta tabla (genera un parser de descenso recursivo), pero toma las mismas
 * decisiones: cada switch sobre el siguiente token en AuraParser.java es una fila de esta matriz.
 * Esta clase sirve para mostrar y comprobar esas decisiones.
 *
 * Para que se lea bien con lector de pantalla y en cualquier consola se usa solo texto ASCII:
 * "->" en lugar de la flecha y "epsilon" en lugar del simbolo de la cadena vacia.
 */

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public class MatrizPredictiva
{
    static final String EPSILON = "epsilon";
    static final String FIN = "$";
    static final String INICIAL = "Init";

    // una produccion A -> X1 X2 ... Xn (lado derecho vacio = epsilon)
    static class Produccion
    {
        int numero;
        String izq;
        List<String> der;

        Produccion(int numero, String izq, List<String> der) { this.numero = numero; this.izq = izq; this.der = der; }

        String ladoDerecho() { return der.isEmpty() ? EPSILON : String.join(" ", der); }
        String texto()       { return izq + " -> " + ladoDerecho(); }
    }

    List<Produccion> producciones = new ArrayList<Produccion>();
    List<String> noTerminales = new ArrayList<String>();      // en orden de definicion
    List<String> terminales = new ArrayList<String>();        // en orden de primera aparicion
    Map<String, Set<String>> first = new LinkedHashMap<String, Set<String>>();
    Map<String, Set<String>> follow = new LinkedHashMap<String, Set<String>>();
    Map<String, Map<String, List<Produccion>>> matriz = new LinkedHashMap<String, Map<String, List<Produccion>>>();

    public MatrizPredictiva()
    {
        definirGramatica();
        calcularTerminales();
        calcularFirst();
        calcularFollow();
        construirMatriz();
    }

    /* ---------------- gramatica de Aura en BNF ----------------
       cada ( X )* de Grammar.jj es una lista recursiva por la derecha con epsilon,
       cada ( X )? es un no terminal que puede ser vacio y cada grupo ( a | b ) tiene su propio no terminal */
    void definirGramatica()
    {
        regla("Init", "SaltosOpc ListaSentencias PUNTO SaltosOpc EOF");
        regla("SaltosOpc", "NEWL SaltosOpc", "");
        regla("Saltos", "NEWL SaltosOpc");
        regla("ListaSentencias", "Sentencia ListaSentencias", "");
        regla("Sentencia", "BloqueCifrado", "BloqueDescifrado", "BloqueCodificar", "BloqueDecodificar", "BloqueHuella",
              "ComandoIdentificar", "ComandoProbar", "ComandoImprimir", "ComandoGuardar");

        regla("BloqueCifrado", "CIFR AlgoritmoCifrado Saltos CamposCifrado FIN CierreCifrado Saltos");
        regla("CamposCifrado", "CampoCifrado CamposCifrado", "");
        regla("CampoCifrado", "EntradaM Valor Saltos", "Llave Valor Saltos", "SalidaC ID Saltos");
        regla("CierreCifrado", "CIFR", "");

        regla("BloqueDescifrado", "DESC AlgoritmoCifrado Saltos CamposDescifrado FIN CierreDescifrado Saltos");
        regla("CamposDescifrado", "CampoDescifrado CamposDescifrado", "");
        regla("CampoDescifrado", "EntradaC Valor Saltos", "Llave Valor Saltos", "SalidaM ID Saltos");
        regla("CierreDescifrado", "DESC", "");

        regla("BloqueCodificar", "CODI BASE64 Saltos CamposCodificar FIN CierreCodificar Saltos");
        regla("CamposCodificar", "CampoCodificar CamposCodificar", "");
        regla("CampoCodificar", "EntradaM Valor Saltos", "SalidaC ID Saltos");
        regla("CierreCodificar", "CODI", "");

        regla("BloqueDecodificar", "DECO BASE64 Saltos CamposDecodificar FIN CierreDecodificar Saltos");
        regla("CamposDecodificar", "CampoDecodificar CamposDecodificar", "");
        regla("CampoDecodificar", "EntradaC Valor Saltos", "SalidaM ID Saltos");
        regla("CierreDecodificar", "DECO", "");

        regla("BloqueHuella", "HUELLA AlgoritmoHash Saltos CamposHuella FIN CierreHuella Saltos");
        regla("CamposHuella", "CampoHuella CamposHuella", "");
        regla("CampoHuella", "EntradaM Valor Saltos", "SalidaC ID Saltos");
        regla("CierreHuella", "HUELLA", "");

        regla("ComandoIdentificar", "IDENT Valor Saltos");
        regla("ComandoProbar", "PROB CESAR Valor Saltos");
        regla("ComandoImprimir", "IMPR Valor Saltos");
        regla("ComandoGuardar", "GUAR Valor DestinoArchivo Saltos");
        regla("DestinoArchivo", "EN ARCH Valor", "");

        regla("AlgoritmoCifrado", "AES128", "AES256", "CHACHA", "CESAR", "VIGNR", "XOR");
        regla("AlgoritmoHash", "SHA256", "SHA512", "SHA3");
        regla("EntradaM", "TEXTO", "LET_M");
        regla("EntradaC", "TEXTO", "LET_C");
        regla("Llave", "CLAV", "LET_K");
        regla("SalidaC", "RESUL", "LET_C");
        regla("SalidaM", "RESUL", "LET_M");
        regla("Valor", "STRING", "ID", "NUM");
    }

    // agrega las producciones A -> alternativa; "" es la cadena vacia
    void regla(String izq, String... alternativas)
    {
        noTerminales.add(izq);
        for (String alt : alternativas)
        {
            List<String> der = alt.isEmpty() ? new ArrayList<String>() : Arrays.asList(alt.split(" "));
            producciones.add(new Produccion(producciones.size() + 1, izq, der));
        }
    }

    boolean esNoTerminal(String s) { return noTerminales.contains(s); }

    void calcularTerminales()
    {
        for (Produccion p : producciones)
            for (String x : p.der)
                if (!esNoTerminal(x) && !terminales.contains(x)) terminales.add(x);
    }

    /* ---------------- FIRST ---------------- */

    // FIRST de una secuencia X1 X2 ... Xn
    Set<String> firstDe(List<String> secuencia)
    {
        Set<String> r = new LinkedHashSet<String>();
        for (String x : secuencia)
        {
            Set<String> fx = esNoTerminal(x) ? first.get(x) : Collections.singleton(x);
            for (String a : fx) if (!a.equals(EPSILON)) r.add(a);
            if (!fx.contains(EPSILON)) return r;   // X no puede ser vacio: aqui termina
        }
        r.add(EPSILON);                            // todos pueden ser vacios (o la secuencia es vacia)
        return r;
    }

    // se repite hasta que ningun conjunto cambie (punto fijo)
    void calcularFirst()
    {
        for (String a : noTerminales) first.put(a, new LinkedHashSet<String>());
        boolean cambio = true;
        while (cambio)
        {
            cambio = false;
            for (Produccion p : producciones)
                if (first.get(p.izq).addAll(firstDe(p.der))) cambio = true;
        }
    }

    /* ---------------- FOLLOW ---------------- */

    void calcularFollow()
    {
        for (String a : noTerminales) follow.put(a, new LinkedHashSet<String>());
        follow.get(INICIAL).add(FIN);                                   // regla 1

        boolean cambio = true;
        while (cambio)
        {
            cambio = false;
            for (Produccion p : producciones)
                for (int i = 0; i < p.der.size(); i++)
                {
                    String b = p.der.get(i);
                    if (!esNoTerminal(b)) continue;
                    Set<String> resto = firstDe(p.der.subList(i + 1, p.der.size()));
                    Set<String> agregar = new LinkedHashSet<String>(resto);
                    agregar.remove(EPSILON);                            // regla 2
                    if (resto.contains(EPSILON)) agregar.addAll(follow.get(p.izq));   // regla 3
                    if (follow.get(b).addAll(agregar)) cambio = true;
                }
        }
    }

    /* ---------------- matriz M[A, a] ---------------- */

    void construirMatriz()
    {
        for (String a : noTerminales) matriz.put(a, new LinkedHashMap<String, List<Produccion>>());
        for (Produccion p : producciones)
        {
            Set<String> f = firstDe(p.der);
            for (String a : f) if (!a.equals(EPSILON)) poner(p, a);              // regla 1
            if (f.contains(EPSILON))
                for (String b : follow.get(p.izq)) poner(p, b);                    // regla 2
        }
    }

    void poner(Produccion p, String terminal)
    {
        Map<String, List<Produccion>> fila = matriz.get(p.izq);
        if (!fila.containsKey(terminal)) fila.put(terminal, new ArrayList<Produccion>());
        if (!fila.get(terminal).contains(p)) fila.get(terminal).add(p);
    }

    // celdas con mas de una produccion
    List<String> conflictos()
    {
        List<String> r = new ArrayList<String>();
        for (String a : noTerminales)
            for (Map.Entry<String, List<Produccion>> c : matriz.get(a).entrySet())
                if (c.getValue().size() > 1) r.add("M[" + a + ", " + c.getKey() + "]");
        return r;
    }

    boolean esLL1() { return conflictos().isEmpty(); }

    // columnas de la matriz: los terminales y el fin de entrada
    List<String> columnas()
    {
        List<String> c = new ArrayList<String>(terminales);
        c.add(FIN);
        return c;
    }

    // ordena un conjunto segun el orden de las columnas, con epsilon al final
    String conjunto(Set<String> s)
    {
        List<String> r = new ArrayList<String>();
        for (String t : columnas()) if (s.contains(t)) r.add(t);
        if (s.contains(EPSILON)) r.add(EPSILON);
        return "{" + String.join(", ", r) + "}";
    }

    /* ---------------- impresion ---------------- */

    public void imprimir()
    {
        System.out.println("\nMatriz predictiva LL(1)");
        System.out.println("\nGramatica de Aura en BNF: " + noTerminales.size() + " no terminales, "
                           + terminales.size() + " terminales y " + producciones.size() + " producciones.");
        for (Produccion p : producciones)
            System.out.println("  " + p.numero + ". " + p.texto());

        System.out.println("\nConjuntos FIRST y FOLLOW:");
        List<String[]> ff = new ArrayList<String[]>();
        ff.add(new String[] { "No terminal", "FIRST", "FOLLOW" });
        for (String a : noTerminales) ff.add(new String[] { a, conjunto(first.get(a)), conjunto(follow.get(a)) });
        AuraParser.imprimirTabla(ff);

        // la matriz completa tiene muchas columnas; se imprime por producciones:
        // en que celdas M[A, a] aparece cada produccion. Las celdas que no aparecen estan vacias (error)
        System.out.println("\nMatriz predictiva (celdas no vacias; las demas celdas son errores sintacticos):");
        List<String[]> m = new ArrayList<String[]>();
        m.add(new String[] { "No terminal", "Con el token", "Produccion" });
        for (Produccion p : producciones)
        {
            List<String> tokens = new ArrayList<String>();
            for (String t : columnas())
            {
                List<Produccion> celda = matriz.get(p.izq).get(t);
                if (celda != null && celda.contains(p)) tokens.add(t);
            }
            m.add(new String[] { p.izq, String.join(", ", tokens), p.texto() });
        }
        AuraParser.imprimirTabla(m);

        List<String> c = conflictos();
        if (c.isEmpty())
            System.out.println("\nVerificacion: ninguna celda tiene mas de una produccion, la gramatica es LL(1).");
        else
            System.out.println("\nVerificacion: la gramatica NO es LL(1), hay conflictos en: " + String.join(", ", c));
    }

    /* ---------------- archivos CSV ---------------- */

    static String csv(String campo)
    {
        return "\"" + campo.replace("\"", "\"\"") + "\"";
    }

    // matriz completa (una columna por terminal) y tabla de FIRST y FOLLOW, para abrirlas en una hoja de calculo
    public void guardarCsv(File archivoMatriz, File archivoFirstFollow) throws IOException
    {
        StringBuilder sb = new StringBuilder(csv("No terminal"));
        for (String t : columnas()) sb.append(",").append(csv(t));
        sb.append("\n");
        for (String a : noTerminales)
        {
            sb.append(csv(a));
            for (String t : columnas())
            {
                List<Produccion> celda = matriz.get(a).get(t);
                String texto = "";
                if (celda != null)
                {
                    List<String> ps = new ArrayList<String>();
                    for (Produccion p : celda) ps.add(p.texto());
                    texto = String.join(" / ", ps);
                }
                sb.append(",").append(csv(texto));
            }
            sb.append("\n");
        }
        Files.write(archivoMatriz.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));

        StringBuilder ff = new StringBuilder(csv("No terminal") + "," + csv("FIRST") + "," + csv("FOLLOW") + "\n");
        for (String a : noTerminales)
            ff.append(csv(a)).append(",").append(csv(conjunto(first.get(a)))).append(",").append(csv(conjunto(follow.get(a)))).append("\n");
        Files.write(archivoFirstFollow.toPath(), ff.toString().getBytes(StandardCharsets.UTF_8));
    }

    /* ---------------- traza del analisis LL(1) ---------------- */

    // la pila se muestra con el fondo ($) a la izquierda y el tope a la derecha
    static String pilaTexto(Deque<String> pila)
    {
        List<String> l = new ArrayList<String>(pila);   // el ArrayDeque se recorre del tope al fondo
        Collections.reverse(l);
        return String.join(" ", l);
    }

    // analiza el codigo fuente con la pila y la matriz, e imprime cada paso
    public boolean traza(String fuente)
    {
        // tokens del programa (los comentarios son tokens especiales y no llegan aqui)
        AuraParserTokenManager lexer = new AuraParserTokenManager(new SimpleCharStream(new StringReader(fuente)));
        List<Token> tokens = new ArrayList<Token>();
        Token t;
        do { t = lexer.getNextToken(); tokens.add(t); } while (t.kind != AuraParserConstants.EOF);

        Deque<String> pila = new ArrayDeque<String>();
        pila.push(FIN);
        pila.push(INICIAL);

        List<String[]> pasos = new ArrayList<String[]>();
        pasos.add(new String[] { "Paso", "Pila", "Entrada", "Accion" });

        int i = 0;                  // posicion en la lista de tokens (despues de EOF sigue $)
        boolean aceptada = false;
        String error = null;

        while (true)
        {
            String tope = pila.peek();
            Token actual = (i < tokens.size()) ? tokens.get(i) : null;
            String a = (actual == null) ? FIN : AuraParser.nombreToken(actual.kind);
            String entrada = (actual == null) ? FIN : a + " (linea " + actual.beginLine + ", columna " + actual.beginColumn + ")";
            String antes = pilaTexto(pila);
            String accion;

            if (tope.equals(FIN) && a.equals(FIN))
            {
                pasos.add(new String[] { String.valueOf(pasos.size()), antes, entrada, "aceptar" });
                aceptada = true;
                break;
            }
            if (!esNoTerminal(tope))                       // terminal: debe coincidir con el token
            {
                if (!tope.equals(a))
                {
                    error = "se esperaba " + tope + " y llego " + entrada;
                    pasos.add(new String[] { String.valueOf(pasos.size()), antes, entrada, "error: " + error });
                    break;
                }
                pila.pop();
                i++;
                accion = "coincide " + a;
            }
            else                                           // no terminal: se consulta M[tope, a]
            {
                List<Produccion> celda = matriz.get(tope).get(a);
                if (celda == null)
                {
                    error = "la celda M[" + tope + ", " + a + "] esta vacia, no se esperaba " + entrada;
                    pasos.add(new String[] { String.valueOf(pasos.size()), antes, entrada, "error: " + error });
                    break;
                }
                Produccion p = celda.get(0);
                pila.pop();
                for (int k = p.der.size() - 1; k >= 0; k--) pila.push(p.der.get(k));   // de derecha a izquierda
                accion = p.texto();
            }
            pasos.add(new String[] { String.valueOf(pasos.size()), antes, entrada, accion });
        }

        System.out.println("\nTraza del analisis LL(1) (el tope de la pila esta a la derecha):");
        AuraParser.imprimirTabla(pasos);
        if (aceptada)
            System.out.println("Resultado de la traza: la cadena se acepta en " + (pasos.size() - 1) + " pasos.");
        else
            System.out.println("Resultado de la traza: la cadena se rechaza, " + error + ".");
        return aceptada;
    }
}
