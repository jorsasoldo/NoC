import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Tabla_errores
{
    public static final String LEXICO = "LEXICO";
    public static final String SINTACTICO = "SINTACTICO";
    public static final String SEMANTICO = "SEMANTICO";
    public static final String INTERNO = "INTERNO";

    private final List<Error_compilador> errores = new ArrayList<>();

    //ERRORES LEXICOS (LEX-xx)

    //Indica si el token es de error (osea no debe pasar al parser)
    public static boolean es_error(int tipo)
    {
        return tipo == ParserConstants.UNKNOWN || tipo == ParserConstants.ERR_STRING_UNCLOSED || tipo == ParserConstants.ERR_NUMBER || tipo == ParserConstants.ERR_ID || tipo == ParserConstants.ERR_CHAR_LENGTH || tipo == ParserConstants.ERR_CHAR_UNCLOSED || tipo == ParserConstants.ERR_COMMENT_UNCLOSED;
    }

    //Revisa un token si es error lexico, lo registra y retorna true
    public boolean procesar(Token t)
    {
        if(es_error(t.kind))
        {
            registrar(t);

            return true;
        }

        return false;
    }

    //Token valido que se le entrega al parser en lugar del token de error, asi el parser no ve un hueco
    //y no inventa errores sintacticos por culpa de un error lexico (-1 = el token se descarta)
    public static int sustituto(int tipo)
    {
        switch(tipo)
        {
            case ParserConstants.ERR_NUMBER:
                return ParserConstants.FLOAT_LITERAL;

            case ParserConstants.ERR_ID:
                return ParserConstants.ID;

            case ParserConstants.ERR_STRING_UNCLOSED:
                return ParserConstants.STRING_LITERAL;

            case ParserConstants.ERR_CHAR_LENGTH:
            case ParserConstants.ERR_CHAR_UNCLOSED:
                return ParserConstants.CHAR_LITERAL;

            default: //UNKNOWN y comentario sin cerrar
                return -1;
        }
    }

    //Un int es de 32 bits: de -2147483648 a 2147483647
    //Con el signo '-' pegado al literal el limite llega a 2147483648 (el '-' es un token aparte, por eso el parser avisa si lo hay)
    public static boolean entero_fuera_de_rango(String texto, boolean negativo)
    {
        BigInteger valor = new BigInteger(texto);
        BigInteger limite = BigInteger.valueOf(negativo ? 2147483648L : 2147483647L);

        return valor.compareTo(limite) > 0;
    }

    //Acorta el lexema para que la tabla no se rompa con textos largos o de varias lineas
    private static String resumir(String lexema)
    {
        String limpio = lexema.replaceAll("[\\r\\n\\t]+", " ");

        return limpio.length() > 14 ? limpio.substring(0, 11) + "..." : limpio;
    }

    //Clasifica el token del tipo de error y lo agrega a la tabla
    public void registrar(Token t)
    {
        String codigo, descripcion;

        switch(t.kind)
        {
            case ParserConstants.UNKNOWN:
                codigo = "LEX-01";
                descripcion = "Caracter no reconocido";
                break;

            case ParserConstants.ERR_STRING_UNCLOSED:
                codigo = "LEX-02";
                descripcion = "Cadena sin cerrar (falta la comilla doble final)";
                break;

            case ParserConstants.ERR_NUMBER:
                codigo = "LEX-03";
                descripcion = "Numero mal formado";
                break;

            case ParserConstants.ERR_ID:
                codigo = "LEX-04";
                descripcion = "Identificador mal formado (no puede empezar con digito)";
                break;

            case ParserConstants.ERR_CHAR_LENGTH:
                codigo = "LEX-05";
                descripcion = "Caracter invalido (debe contener exactamente un caracter)";
                break;

            case ParserConstants.ERR_CHAR_UNCLOSED:
                codigo = "LEX-06";
                descripcion = "Caracter sin cerrar (falta la comilla simple final)";
                break;

            case ParserConstants.ERR_COMMENT_UNCLOSED:
                codigo = "LEX-08";
                descripcion = "Comentario de bloque sin cerrar (falta */)";
                break;

            default:
                codigo = "LEX-??";
                descripcion = "Error lexico desconocido";
        }

        agregar(LEXICO, codigo, descripcion, t.image, t.beginLine, t.beginColumn);
    }

    //ERRORES SEMANTICOS (SEM-xx)
    public void registrar_rango(Token t, boolean negativo)
    {
        String rango = negativo ? "minimo -2147483648" : "maximo 2147483647";

        agregar(SEMANTICO, "SEM-01", "Entero fuera de rango (" + rango + ")", t.image, t.beginLine, t.beginColumn);
    }

    //Red de seguridad: un TokenMgrError que no paso por ningun patron de error
    public void registrar_lexico_no_registrado(TokenMgrError e)
    {
        agregar(LEXICO, "LEX-99", "Error lexico no clasificado: " + resumir(String.valueOf(e.getMessage())), "-", 0, 0);
    }

    /* ERRORES SINTACTICOS (SIN-xx)

    SIN-01  Falta ';'
    SIN-02  '=' (asignacion) donde va una comparacion
    SIN-03  Falta '@' antes de una palabra reservada
    SIN-04  Llaves: falta '{', falta '}' o '}' sobrante
    SIN-05  Falta ')'
    SIN-06  Se esperaba una expresion
    SIN-07  Se esperaba un identificador
    SIN-00  Cualquier otro error sintactico (mensaje generico armado con lo que el parser esperaba)
    SIN-99  Se alcanzo el maximo de errores sintacticos a reportar*/

    //Clasifica un ParseException. Todo lo que no tenga regla propia cae en SIN-00
    public void registrar_sintactico(ParseException e)
    {
        Token ultimo = e.currentToken;                          //ultimo token consumido bien
        Token f = (ultimo != null) ? ultimo.next : null;        //token que el parser no esperaba

        if(f == null)
        {
            agregar(SINTACTICO, "SIN-00", "Error sintactico: " + resumir(String.valueOf(e.getMessage())), "-", 0, 0);
            return;
        }

        Set<Integer> esperados = new LinkedHashSet<>();

        if(e.expectedTokenSequences != null)
            for(int[] secuencia : e.expectedTokenSequences)
                esperados.add(secuencia[0]);

        clasificar(f, ultimo, esperados);
    }

    private void clasificar(Token f, Token ultimo, Set<Integer> esp)
    {
        int k = f.kind;
        boolean eof = (k == ParserConstants.EOF);
        String encontrado = eof ? "fin de archivo" : "'" + f.image + "'";
        String lexema = eof ? "EOF" : f.image;

        //Los errores de "falta algo" se reportan justo despues del ultimo token valido
        //(ahi es donde el programador lo olvido) y no donde el parser se dio cuenta
        int dl = (ultimo.endLine > 0) ? ultimo.endLine : f.beginLine;
        int dc = (ultimo.endLine > 0) ? ultimo.endColumn + 1 : f.beginColumn;

        if(k == ParserConstants.VALUE_ASSIGN && esp.contains(ParserConstants.EQ))
            agregar(SINTACTICO, "SIN-02", "Se uso '=' (asignacion) donde se esperaba una comparacion, quisiste decir '=='?", lexema, f.beginLine, f.beginColumn);

        else if(esp.contains(ParserConstants.AT) && !esp.contains(ParserConstants.INT_LITERAL) && lleva_arroba(k))
            agregar(SINTACTICO, "SIN-03", "Falta '@' antes de " + encontrado, lexema, f.beginLine, f.beginColumn);

        else if(esp.contains(ParserConstants.SEPARATOR))
            agregar(SINTACTICO, "SIN-01", "Falta ';' al final de la sentencia (se encontro " + encontrado + ")", ";", dl, dc);

        else if(k == ParserConstants.CLOSE && !esp.contains(ParserConstants.CLOSE))
            agregar(SINTACTICO, "SIN-04", "'}' sin su '{' correspondiente", lexema, f.beginLine, f.beginColumn);

        else if(eof && esp.contains(ParserConstants.CLOSE))
            agregar(SINTACTICO, "SIN-04", "Falta '}': hay un bloque sin cerrar al llegar al fin de archivo", "}", f.beginLine, f.beginColumn);

        else if(esp.contains(ParserConstants.OPEN))
            agregar(SINTACTICO, "SIN-04", "Falta '{' para abrir el bloque (se encontro " + encontrado + ")", "{", dl, dc);

        else if(esp.contains(ParserConstants.PARAM_CLOSE))
            agregar(SINTACTICO, "SIN-05", "Falta ')' (se encontro " + encontrado + ")", ")", dl, dc);

        else if(esp.contains(ParserConstants.INT_LITERAL) && esp.contains(ParserConstants.ID))
            agregar(SINTACTICO, "SIN-06", "Se esperaba una expresion y se encontro " + encontrado, lexema, f.beginLine, f.beginColumn);

        else if(esp.size() == 1 && esp.contains(ParserConstants.ID))
            agregar(SINTACTICO, "SIN-07", "Se esperaba un identificador y se encontro " + encontrado, lexema, f.beginLine, f.beginColumn);

        else
            agregar(SINTACTICO, "SIN-00", "Se encontro " + encontrado + " y se esperaba: " + lista(esp), lexema, f.beginLine, f.beginColumn);
    }

    //Palabras reservadas que siempre se escriben con '@' delante
    private static boolean lleva_arroba(int k)
    {
        switch(k)
        {
            case ParserConstants.IF:
            case ParserConstants.ELSE:
            case ParserConstants.SWITCH:
            case ParserConstants.FOR:
            case ParserConstants.WHILE:
            case ParserConstants.DO:
            case ParserConstants.VARIABLE:
            case ParserConstants.CONSTANT:
            case ParserConstants.FUNCTION:
            case ParserConstants.RETURN:
            case ParserConstants.BREAK:
            case ParserConstants.TOOLS:
                return true;

            default:
                return false;
        }
    }

    //Arma el "se esperaba: ..." agrupando los tokens parecidos para que el mensaje no sea una lista de 20 cosas
    private static String lista(Set<Integer> esp)
    {
        Set<String> partes = new LinkedHashSet<>();

        for(int k : esp)
        {
            switch(k)
            {
                case ParserConstants.INTEGER:
                case ParserConstants.FLOAT:
                case ParserConstants.BOOLEAN:
                case ParserConstants.CHARACTER:
                case ParserConstants.STRING:
                    partes.add("un tipo de dato");
                    break;

                case ParserConstants.INT_LITERAL:
                case ParserConstants.FLOAT_LITERAL:
                case ParserConstants.CHAR_LITERAL:
                case ParserConstants.STRING_LITERAL:
                case ParserConstants.BOOLEAN_VALUE:
                    partes.add("un valor literal");
                    break;

                case ParserConstants.AND:
                case ParserConstants.OR:
                case ParserConstants.NOT:
                case ParserConstants.LT:
                case ParserConstants.GT:
                case ParserConstants.LE:
                case ParserConstants.GE:
                case ParserConstants.EQ:
                case ParserConstants.NE:
                case ParserConstants.PLUS:
                case ParserConstants.MINUS:
                case ParserConstants.STAR:
                case ParserConstants.SLASH:
                    partes.add("un operador");
                    break;

                case ParserConstants.ID:
                    partes.add("un identificador");
                    break;

                case ParserConstants.EOF:
                    partes.add("fin de archivo");
                    break;

                default:
                    //tokenImage trae los simbolos como "\";\"" -> queda ';'
                    partes.add(ParserConstants.tokenImage[k].replace('"', '\''));
            }
        }

        List<String> todas = new ArrayList<>(partes);

        if(todas.size() > 8)
            return String.join(", ", todas.subList(0, 8)) + ", ...";

        return String.join(", ", todas);
    }

    //Se llego al maximo de errores sintacticos: se deja constancia y el parser sigue sin reportar mas
    public void registrar_tope(int maximo)
    {
        agregar(SINTACTICO, "SIN-99", "Se alcanzo el maximo de " + maximo + " errores sintacticos: no se reportan mas", "-", 0, 0);
    }

    //ERRORES INTERNOS (INT-xx): bugs del analizador, no del programa analizado

    public void registrar_interno(Throwable t)
    {
        agregar(INTERNO, "INT-01", "Error interno del analizador: " + resumir(String.valueOf(t)), "-", 0, 0);
    }

    //TABLA

    private void agregar(String fase, String codigo, String descripcion, String lexema, int linea, int columna)
    {
        errores.add(new Error_compilador(fase, codigo, descripcion, resumir(lexema), linea, columna));
    }

    public boolean hayErrores()
    {
        return !errores.isEmpty();
    }

    public int contar(String fase)
    {
        int n = 0;

        for(Error_compilador e : errores)
            if(e.fase.equals(fase))
                n++;

        return n;
    }

    public int total()
    {
        return errores.size();
    }

    public void imprimir()
    {
        System.out.println();

        System.out.println("=== TABLA DE ERRORES ===");

        if(errores.isEmpty())
        {
            System.out.println("Sin errores.");
            return;
        }

        //El orden de deteccion no es el del archivo (el lexer va un token adelante del parser): se ordena por posicion
        List<Error_compilador> ordenados = new ArrayList<>(errores);
        ordenados.sort(Comparator.comparingInt((Error_compilador e) -> e.linea).thenComparingInt(e -> e.columna));

        System.out.printf("%-8s %-16s %-10s %s%n", "CODIGO", "LEXEMA", "POSICION", "DESCRIPCION");

        for(Error_compilador e : ordenados)
            System.out.printf("%-8s %-16s L%-3d C%-4d %s%n", e.codigo, e.lexema, e.linea, e.columna, e.descripcion);

        System.out.println("Total de errores: " + errores.size() + " (lexicos: " + contar(LEXICO) + ", sintacticos: " + contar(SINTACTICO) + ", semanticos: " + contar(SEMANTICO) + ", internos: " + contar(INTERNO) + ")");
    }
}