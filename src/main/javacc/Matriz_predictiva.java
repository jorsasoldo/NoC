import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Matriz_predictiva
{
    public static final String EPS = "\u03B5";
    public static final String FLECHA = "\u2192";
    public static final String FIN = "$";

    //Terminales que no son una palabra reservada ni un simbolo (son una clase de token)
    private static final Set<String> CLASES_TOKEN = new LinkedHashSet<>(Arrays.asList("ID", "INT_LIT", "FLOAT_LIT", "CHAR_LIT", "STR_LIT"));

    public static class Produccion
    {
        public final int numero;
        public final String izq;
        public final List<String> der; //vacia = epsilon

        public Produccion(int numero, String izq, List<String> der)
        {
            this.numero = numero;
            this.izq = izq;
            this.der = der;
        }

        public String lado_derecho()
        {
            return der.isEmpty() ? EPS : String.join(" ", der);
        }

        public String texto()
        {
            return izq + " " + FLECHA + " " + lado_derecho();
        }
    }

    private final List<Produccion> producciones = new ArrayList<>();
    private final List<String> no_terminales = new ArrayList<>(); //en orden de definicion
    private final List<String> terminales = new ArrayList<>();    //en orden de primera aparicion
    private final List<String> orden = new ArrayList<>();         //terminales + epsilon + $ (para ordenar los conjuntos)
    private final Map<String, Set<String>> first = new LinkedHashMap<>();
    private final Map<String, Set<String>> follow = new LinkedHashMap<>();
    private final Map<String, Map<String, List<Produccion>>> matriz = new LinkedHashMap<>();
    private final String inicial = "Programa";

    public Matriz_predictiva()
    {
        definir_gramatica();
        calcular_terminales();
        calcular_first();
        calcular_follow();
        construir_matriz();
    }

    //Gramatica LL(1) de NoC
    //Cada alternativa es una cadena de simbolos separados por espacio y "\u03B5" es la cadena vacia
    //todo simbolo que no sea no terminal es un terminal
    private void definir_gramatica()
    {
        //Estructura del programa
        regla("Programa", "Global Programa", EPS);
        regla("Global", "DeclaracionFunc", "Sentencia");

        regla("Sentencia", "DeclaracionVar", "DeclaracionConst", "SentenciaIf", "SentenciaSwitch", "SentenciaWhile",
                "SentenciaFor", "SentenciaDoWhile", "SentenciaReturn", "SentenciaBreak", "LlamadaTools ;", "Asignacion ;");

        regla("Bloque", "{ ListaSent }");
        regla("ListaSent", "Sentencia ListaSent", EPS);

        //Declaraciones
        regla("DeclaracionVar", "@var : TipoDato ID AsignOpt ;");
        regla("AsignOpt", "= Expresion", EPS);
        regla("DeclaracionConst", "@const : TipoDato ID = Expresion ;");
        regla("DeclaracionFunc", "@func : TipoDato ID ParamsOpt Bloque");
        regla("ParamsOpt", "( ListaParamsOpt )", EPS);
        regla("ListaParamsOpt", "TipoDato ID ListaParamsRest", EPS);
        regla("ListaParamsRest", ", TipoDato ID ListaParamsRest", EPS);
        regla("TipoDato", "int", "float", "boolean", "char", "string");

        //Estructuras de control
        regla("SentenciaIf", "@if Expresion Bloque ElseOpt");
        regla("ElseOpt", "@else Bloque", EPS);

        regla("SentenciaSwitch", "@switch Expresion { ListaCasos DefaultOpt }");
        regla("ListaCasos", "CasoSwitch ListaCasos", EPS);
        regla("CasoSwitch", "case Literal : ListaSent");
        regla("DefaultOpt", "CasoDefault", EPS);
        regla("CasoDefault", "default : ListaSent");

        regla("SentenciaWhile", "@while Expresion Bloque");

        regla("SentenciaFor", "@for InitFor ; Expresion ; PasoFor Bloque");
        regla("InitFor", "@var : TipoDato ID = Expresion", "ID = Expresion");
        regla("PasoFor", "ID PasoResto");
        regla("PasoResto", "++", "--", "= Expresion");

        regla("SentenciaDoWhile", "@do Bloque @while Expresion ;");

        regla("SentenciaReturn", "@return ExprOpt ;");
        regla("SentenciaBreak", "@break ;");
        regla("ExprOpt", "Expresion", EPS);

        //Asignacion o llamada a funcion de usuario como sentencia
        regla("Asignacion", "ID AsignResto");
        regla("AsignResto", "= Expresion", "( ArgsOpt )");

        //Libreria tools
        regla("LlamadaTools", "@tools -> NombreFunc ( ArgsOpt )");
        regla("NombreFunc", "add", "subs", "mult", "div", "printf", "puts");
        regla("ArgsOpt", "Expresion ListaArgsRest", EPS);
        regla("ListaArgsRest", ", Expresion ListaArgsRest", EPS);

        //Expresiones (un no terminal por nivel de precedencia, de menor a mayor)
        regla("Expresion", "ExpresionOr");
        regla("ExpresionOr", "ExpresionAnd ExpOr'");
        regla("ExpOr'", "| ExpresionAnd ExpOr'", EPS);
        regla("ExpresionAnd", "ExpresionRel ExpAnd'");
        regla("ExpAnd'", "& ExpresionRel ExpAnd'", EPS);
        regla("ExpresionRel", "ExpresionArit ExpRel'");
        regla("ExpRel'", "OpRel ExpresionArit", EPS);
        regla("OpRel", "<", ">", "<=", ">=", "==", "!=");
        regla("ExpresionArit", "Termino ExpArit'");
        regla("ExpArit'", "+ Termino ExpArit'", "- Termino ExpArit'", EPS);
        regla("Termino", "Factor Termino'");
        regla("Termino'", "* Factor Termino'", "/ Factor Termino'", EPS);
        regla("Factor", "- Primario", "! Primario", "Primario");
        regla("Primario", "Literal", "ID LlamadaOpt", "LlamadaTools", "( Expresion )");
        regla("LlamadaOpt", "( ArgsOpt )", EPS);
        regla("Literal", "INT_LIT", "FLOAT_LIT", "CHAR_LIT", "STR_LIT", "true", "false");
    }

    private void regla(String izq, String... alternativas)
    {
        if(!no_terminales.contains(izq))
            no_terminales.add(izq);

        for(String alt : alternativas)
        {
            List<String> der = new ArrayList<>();

            for(String s : alt.trim().split("\\s+"))
                if(!s.equals(EPS))
                    der.add(s);

            producciones.add(new Produccion(producciones.size() + 1, izq, der));
        }
    }

    public boolean es_no_terminal(String s)
    {
        return no_terminales.contains(s);
    }

    //Todo simbolo que no es no terminal es terminal
    //(si empieza con mayuscula y no es una clase de token es un no terminal que se olvido definir)
    private void calcular_terminales()
    {
        for(Produccion p : producciones)
            for(String s : p.der)
            {
                if(es_no_terminal(s) || terminales.contains(s))
                    continue;

                if(Character.isUpperCase(s.charAt(0)) && !CLASES_TOKEN.contains(s))
                    throw new IllegalStateException("No terminal sin definir en la gramatica: " + s);

                terminales.add(s);
            }

        orden.addAll(terminales);
        orden.add(EPS);
        orden.add(FIN);
    }

    //FIRST de una secuencia de simbolos a partir de la posicion "desde"
    private Set<String> first_de(List<String> secuencia, int desde)
    {
        Set<String> r = new LinkedHashSet<>();

        for(int i = desde; i < secuencia.size(); i++)
        {
            String x = secuencia.get(i);

            if(!es_no_terminal(x))
            {
                r.add(x);

                return r;
            }

            for(String t : first.get(x))
                if(!t.equals(EPS))
                    r.add(t);

            if(!first.get(x).contains(EPS))
                return r;
        }

        //Toda la secuencia puede derivar epsilon (o estaba vacia)
        r.add(EPS);

        return r;
    }

    //Se repite hasta que ningun conjunto cambie (punto fijo)
    private void calcular_first()
    {
        for(String nt : no_terminales)
            first.put(nt, new LinkedHashSet<>());

        boolean cambio = true;

        while(cambio)
        {
            cambio = false;

            for(Produccion p : producciones)
                if(first.get(p.izq).addAll(first_de(p.der, 0)))
                    cambio = true;
        }
    }

    private void calcular_follow()
    {
        for(String nt : no_terminales)
            follow.put(nt, new LinkedHashSet<>());

        //$ esta en FOLLOW del simbolo inicial
        follow.get(inicial).add(FIN);

        boolean cambio = true;

        while(cambio)
        {
            cambio = false;

            for(Produccion p : producciones)
                for(int i = 0; i < p.der.size(); i++)
                {
                    String b = p.der.get(i);

                    if(!es_no_terminal(b))
                        continue;

                    //Si A -> alfa B beta: FIRST(beta) sin epsilon va a FOLLOW(B)
                    Set<String> fb = first_de(p.der, i + 1);

                    for(String t : fb)
                        if(!t.equals(EPS) && follow.get(b).add(t))
                            cambio = true;

                    //Si A -> alfa B  o  epsilon esta en FIRST(beta): FOLLOW(A) va a FOLLOW(B)
                    if(fb.contains(EPS) && follow.get(b).addAll(follow.get(p.izq)))
                        cambio = true;
                }
        }
    }

    private void construir_matriz()
    {
        for(String nt : no_terminales)
            matriz.put(nt, new LinkedHashMap<>());

        for(Produccion p : producciones)
        {
            Set<String> fa = first_de(p.der, 0);

            //Regla 1
            for(String a : fa)
                if(!a.equals(EPS))
                    poner(p, a);

            //Regla 2
            if(fa.contains(EPS))
                for(String b : follow.get(p.izq))
                    poner(p, b);
        }
    }

    private void poner(Produccion p, String terminal)
    {
        matriz.get(p.izq).computeIfAbsent(terminal, k -> new ArrayList<>()).add(p);
    }

    //Celdas con mas de una produccion
    public List<String> conflictos()
    {
        List<String> r = new ArrayList<>();

        for(String nt : no_terminales)
            for(Map.Entry<String, List<Produccion>> celda : matriz.get(nt).entrySet())
                if(celda.getValue().size() > 1)
                {
                    StringBuilder sb = new StringBuilder("M[" + nt + ", " + celda.getKey() + "] =");

                    for(Produccion p : celda.getValue())
                        sb.append("   (").append(p.numero).append(") ").append(p.texto());

                    r.add(sb.toString());
                }

        return r;
    }

    public boolean es_ll1()
    {
        return conflictos().isEmpty();
    }

    /* ---------- Salida ---------- */

    private List<String> ordenar(Set<String> conjunto)
    {
        List<String> r = new ArrayList<>(conjunto);

        r.sort((x, y) -> Integer.compare(orden.indexOf(x), orden.indexOf(y)));

        return r;
    }

    private String conjunto_texto(Set<String> conjunto)
    {
        return "{ " + String.join(", ", ordenar(conjunto)) + " }";
    }

    //La consola de Windows puede no mostrar los simbolos Unicode, por eso en pantalla van en ASCII
    private static String ascii(String s)
    {
        return s.replace(EPS, "eps").replace(FLECHA, "->");
    }

    public String reporte()
    {
        StringBuilder sb = new StringBuilder();

        sb.append("=== GRAMATICA LL(1) DE NoC ===\n");
        sb.append(String.format("Producciones: %d   No terminales: %d   Terminales: %d%n%n", producciones.size(), no_terminales.size(), terminales.size()));

        for(Produccion p : producciones)
            sb.append(String.format("%3d  %s%n", p.numero, p.texto()));

        sb.append("\n=== CONJUNTOS FIRST ===\n");

        for(String nt : no_terminales)
            sb.append(String.format("FIRST(%s)%s= %s%n", nt, " ".repeat(Math.max(1, 20 - nt.length())), conjunto_texto(first.get(nt))));

        sb.append("\n=== CONJUNTOS FOLLOW ===\n");

        for(String nt : no_terminales)
            sb.append(String.format("FOLLOW(%s)%s= %s%n", nt, " ".repeat(Math.max(1, 19 - nt.length())), conjunto_texto(follow.get(nt))));

        sb.append("\n=== MATRIZ PREDICTIVA M[A, a] ===\n");
        sb.append("(cada linea agrupa los terminales 'a' de una misma produccion; las celdas no listadas son error)\n");

        for(String nt : no_terminales)
        {
            sb.append("\n").append(nt).append("\n");

            for(Produccion p : producciones)
            {
                if(!p.izq.equals(nt))
                    continue;

                Set<String> columnas = new LinkedHashSet<>();

                for(Map.Entry<String, List<Produccion>> celda : matriz.get(nt).entrySet())
                    if(celda.getValue().contains(p))
                        columnas.add(celda.getKey());

                sb.append(String.format("    %-60s %s (%d)%n", conjunto_texto(columnas), p.texto(), p.numero));
            }
        }

        sb.append("\n=== VERIFICACION LL(1) ===\n");

        List<String> conflictos = conflictos();

        if(conflictos.isEmpty())
            sb.append("La gramatica ES LL(1): ninguna celda M[A, a] tiene mas de una produccion.\n");

        else
        {
            sb.append("La gramatica NO es LL(1). Celdas con conflicto: " + conflictos.size() + "\n");

            for(String c : conflictos)
                sb.append("  ").append(c).append("\n");
        }

        return sb.toString();
    }

    public void imprimir()
    {
        System.out.println();
        System.out.print(ascii(reporte()));
    }

    private static String csv(String campo)
    {
        return "\"" + campo.replace("\"", "\"\"") + "\"";
    }

    //Matriz completa (filas = no terminales, columnas = terminales y $) y tabla FIRST/FOLLOW
    public void guardar_csv(String ruta_matriz, String ruta_first_follow) throws IOException
    {
        StringBuilder m = new StringBuilder("\uFEFF");

        m.append(csv("NT \\ Token"));

        List<String> columnas = new ArrayList<>(terminales);
        columnas.add(FIN);

        for(String c : columnas)
            m.append(",").append(csv(c));

        m.append("\n");

        for(String nt : no_terminales)
        {
            m.append(csv(nt));

            for(String c : columnas)
            {
                List<Produccion> celda = matriz.get(nt).get(c);

                if(celda == null)
                    m.append(",").append(csv("\u2014"));

                else
                {
                    StringBuilder texto = new StringBuilder();

                    for(Produccion p : celda)
                        texto.append(texto.length() > 0 ? " / " : "").append(FLECHA).append(" ").append(p.lado_derecho());

                    m.append(",").append(csv(texto.toString()));
                }
            }

            m.append("\n");
        }

        Files.write(Paths.get(ruta_matriz), m.toString().getBytes(StandardCharsets.UTF_8));

        StringBuilder ff = new StringBuilder("\uFEFF");

        ff.append(csv("No terminal")).append(",").append(csv("FIRST")).append(",").append(csv("FOLLOW")).append("\n");

        for(String nt : no_terminales)
            ff.append(csv(nt)).append(",").append(csv(conjunto_texto(first.get(nt)))).append(",").append(csv(conjunto_texto(follow.get(nt)))).append("\n");

        Files.write(Paths.get(ruta_first_follow), ff.toString().getBytes(StandardCharsets.UTF_8));
    }

    //nalisis LL(1) dirigido por la matriz (traza)

    //Nombre del terminal de la gramatica para un token del lexer (sin fusionar el "@")
    private static String nombre_terminal(Token t)
    {
        switch(t.kind)
        {
            case ParserConstants.EOF:
                return FIN;

            case ParserConstants.ID:
                return "ID";

            case ParserConstants.INT_LITERAL:
                return "INT_LIT";

            case ParserConstants.FLOAT_LITERAL:
                return "FLOAT_LIT";

            case ParserConstants.CHAR_LITERAL:
                return "CHAR_LIT";

            case ParserConstants.STRING_LITERAL:
                return "STR_LIT";

            default:
                return t.image;
        }
    }

    //Palabras que, despues de un "@", forman un unico terminal (k = 2)
    private static boolean sigue_arroba(int tipo)
    {
        switch(tipo)
        {
            case ParserConstants.VARIABLE:
            case ParserConstants.CONSTANT:
            case ParserConstants.FUNCTION:
            case ParserConstants.IF:
            case ParserConstants.ELSE:
            case ParserConstants.SWITCH:
            case ParserConstants.FOR:
            case ParserConstants.WHILE:
            case ParserConstants.DO:
            case ParserConstants.RETURN:
            case ParserConstants.BREAK:
            case ParserConstants.TOOLS:
                return true;

            default:
                return false;
        }
    }

    private static String pila_texto(Deque<String> pila)
    {
        StringBuilder sb = new StringBuilder();
        int n = 0;

        //El tope de la pila va a la izquierda
        for(String s : pila)
        {
            if(n == 9 && pila.size() > 9)
            {
                sb.append("...");
                break;
            }

            sb.append(n > 0 ? " " : "").append(s);
            n++;
        }

        return sb.toString();
    }

    //Analiza el archivo con la matriz predictiva y muestra la traza: pila, token actual y accion
    //Devuelve true si la cadena es aceptada
    public boolean traza(String archivo) throws IOException
    {
        //Se vuelve a leer el archivo con tablas auxiliares propias para no duplicar la tabla de simbolos ni la de errores
        Filtro_lexico fuente = new Filtro_lexico(new SimpleCharStream(new FileReader(archivo)), new Tabla_errores(), new Tabla_simbolos(), false);

        List<Token> tokens = new ArrayList<>();

        while(true)
        {
            Token t = fuente.getNextToken();

            tokens.add(t);

            if(t.kind == ParserConstants.EOF)
                break;
        }

        //Fusion de "@" + palabra en un solo terminal
        List<String> entrada = new ArrayList<>();
        List<Token> origen = new ArrayList<>();

        for(int i = 0; i < tokens.size(); i++)
        {
            Token t = tokens.get(i);

            if(t.kind == ParserConstants.AT && i + 1 < tokens.size() && sigue_arroba(tokens.get(i + 1).kind))
            {
                entrada.add("@" + tokens.get(i + 1).image);
                origen.add(t);
                i++;
            }

            else
            {
                entrada.add(nombre_terminal(t));
                origen.add(t);
            }
        }

        System.out.println();
        System.out.println("=== TRAZA DEL ANALISIS LL(1) ===");
        System.out.printf("%-5s %-58s %-12s %s%n", "PASO", "PILA (tope a la izquierda)", "TOKEN", "ACCION");

        Deque<String> pila = new ArrayDeque<>();

        pila.push(FIN);
        pila.push(inicial);

        int pos = 0;
        int paso = 0;

        while(true)
        {
            String x = pila.peek();
            String a = entrada.get(pos);
            Token t = origen.get(pos);

            paso++;

            //La pila se muestra como estaba ANTES de aplicar la accion (igual que en la tabla del documento)
            String pila_antes = ascii(pila_texto(pila));
            String accion;

            if(x.equals(FIN))
            {
                if(a.equals(FIN))
                {
                    System.out.printf("%-5d %-58s %-12s %s%n", paso, pila_antes, a, "ACEPTAR");
                    System.out.println("Analisis LL(1) por matriz: cadena ACEPTADA (" + (paso - 1) + " pasos).");

                    return true;
                }

                return error_traza(paso, pila_antes, a, t, "se esperaba fin de archivo");
            }

            if(!es_no_terminal(x))
            {
                if(!x.equals(a))
                    return error_traza(paso, pila_antes, a, t, "se esperaba " + x);

                pila.pop();
                pos++;

                accion = "Match '" + x + "'" + (a.equals(t.image) || a.startsWith("@") || a.equals(FIN) ? "" : " (" + t.image + ")");
            }

            else
            {
                List<Produccion> celda = matriz.get(x).get(a);

                if(celda == null)
                    return error_traza(paso, pila_antes, a, t, "se esperaba uno de " + conjunto_texto(new LinkedHashSet<>(matriz.get(x).keySet())) + " (al expandir " + x + ")");

                Produccion p = celda.get(0);

                pila.pop();

                for(int i = p.der.size() - 1; i >= 0; i--)
                    pila.push(p.der.get(i));

                accion = "M[" + x + ", " + a + "] = " + p.texto();
            }

            System.out.printf("%-5d %-58s %-12s %s%n", paso, pila_antes, a, ascii(accion));
        }
    }

    private boolean error_traza(int paso, String pila_antes, String a, Token t, String detalle)
    {
        System.out.printf("%-5d %-58s %-12s %s%n", paso, pila_antes, a, "ERROR");
        System.out.println("ERROR LL(1) en L" + t.beginLine + " C" + t.beginColumn + ": token '" + a + "' inesperado, " + ascii(detalle));
        System.out.println("Analisis LL(1) por matriz: cadena RECHAZADA.");

        return false;
    }
}