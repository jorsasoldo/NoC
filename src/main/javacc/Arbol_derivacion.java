import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

//Arbol de derivacion
//Cada no terminal es un nodo y sus hijos son los no terminales y tokens que deriva (en orden)
public class Arbol_derivacion
{
    public static class Nodo
    {
        //Nombre del no terminal o texto de la hoja
        public final String texto;
        public final boolean terminal;
        public final List<Nodo> hijos = new ArrayList<>();

        public Nodo(String texto, boolean terminal)
        {
            this.texto = texto;
            this.terminal = terminal;
        }

        //Un no terminal sin hijos derivo epsilon
        public boolean es_epsilon()
        {
            return !terminal && hijos.isEmpty();
        }
    }

    //Crea la hoja de un token: simbolos y palabras reservadas entre comillas, ID y literales con su nombre y valor
    public static Nodo hoja(Token t)
    {
        if(t.kind == ParserConstants.EOF)
            return new Nodo("EOF", true);

        switch(t.kind)
        {
            case ParserConstants.ID:
            case ParserConstants.INT_LITERAL:
            case ParserConstants.FLOAT_LITERAL:
            case ParserConstants.CHAR_LITERAL:
            case ParserConstants.STRING_LITERAL:
            case ParserConstants.BOOLEAN_VALUE:
                return new Nodo(Parser.nombre_token(t.kind) + " (" + t.image + ")", true);

            default:
                return new Nodo("'" + t.image + "'", true);
        }
    }

    public static void imprimir(Nodo raiz)
    {
        imprimir(raiz, "", true, true);
    }

    private static void imprimir(Nodo n, String prefijo, boolean ultimo, boolean es_raiz)
    {
        String texto = n.terminal ? n.texto : "<" + n.texto + ">" + (n.es_epsilon() ? " -> epsilon" : "");

        if(es_raiz)
            System.out.println(texto);
        else
            System.out.println(prefijo + (ultimo ? "`-- " : "|-- ") + texto);

        String siguiente = es_raiz ? "" : prefijo + (ultimo ? "    " : "|   ");

        for(int i = 0; i < n.hijos.size(); i++)
            imprimir(n.hijos.get(i), siguiente, i == n.hijos.size() - 1, false);
    }

    private static String escapar(String s)
    {
        return s.replace("#", "#35;").replace("&", "#amp;").replace("\"", "#quot;").replace("<", "#lt;").replace(">", "#gt;");
    }

    public static String a_mermaid(Nodo raiz)
    {
        StringBuilder sb = new StringBuilder("flowchart TD\n");

        generar(raiz, new int[]{0}, -1, sb);

        return sb.toString();
    }

    //Recorrido en preorden
    //Asigna un id a cada nodo, escribe su etiqueta y la arista desde su padre
    private static void generar(Nodo n, int[] contador, int id_padre, StringBuilder sb)
    {
        int id = ++contador[0];

        String etiqueta = n.terminal ? n.texto : "<" + n.texto + ">" + (n.es_epsilon() ? " \u2192 \u03B5" : "");

        sb.append("    n").append(id).append("[\"").append(escapar(etiqueta)).append("\"]\n");

        if(id_padre > 0)
            sb.append("    n").append(id_padre).append(" --> n").append(id).append("\n");

        for(Nodo hijo : n.hijos)
            generar(hijo, contador, id, sb);
    }

    public static int contar(Nodo n)
    {
        int total = 1;

        for(Nodo hijo : n.hijos)
            total += contar(hijo);

        return total;
    }

    public static void guardar_mermaid(Nodo raiz, String ruta) throws IOException
    {
        Files.write(Paths.get(ruta), a_mermaid(raiz).getBytes(StandardCharsets.UTF_8));
    }
}