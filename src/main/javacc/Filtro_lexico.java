//Registra los tokens de error y los ID en la tabla de simbolos
//Un token de error no se tira: se cambia por un token valido del mismo tipo para que el parser no vea un hueco
public class Filtro_lexico extends ParserTokenManager
{
    private final Tabla_errores errores;
    private final Tabla_simbolos simbolos;
    private final boolean ver_tokens;

    //Cantidad de tokens que ya se le entregaron al parser (sirve para detectar errores en cascada)
    public int entregados = 0;

    //Ultimo token de error (cadena o char sin cerrar) que se trago delimitadores (; ) } ...) al llegar hasta el fin de linea.
    //Si el parser falla justo despues de este token, el error sintactico es consecuencia del lexico (el ';' o el ')' estaban
    //dentro del lexema) y el parser no lo reporta
    public Token ultimo_tragon;

    public Filtro_lexico(SimpleCharStream stream, Tabla_errores errores, Tabla_simbolos simbolos, boolean ver_tokens)
    {
        super(stream);

        this.errores = errores;
        this.simbolos = simbolos;
        this.ver_tokens = ver_tokens;

        if(ver_tokens)
            System.out.printf("%-15s %-18s %s%n", "TOKEN", "LEXEMA", "POSICION");
    }

    public Tabla_errores errores()
    {
        return errores;
    }

    //Los unicos tokens de error que consumen hasta el fin de linea (y se pueden llevar un delimitador dentro)
    private static boolean se_traga_delimitadores(Token t)
    {
        if(t.kind != ParserConstants.ERR_STRING_UNCLOSED && t.kind != ParserConstants.ERR_CHAR_UNCLOSED)
            return false;

        for(char c : t.image.toCharArray())
            if(c == ';' || c == ',' || c == '(' || c == ')' || c == '{' || c == '}')
                return true;

        return false;
    }

    @Override
    public Token getNextToken()
    {
        while(true)
        {
            Token t = super.getNextToken();
            int original = t.kind;

            //Un token de error se registra en la tabla
            if(t.kind != ParserConstants.EOF && errores.procesar(t))
            {
                int sustituto = Tabla_errores.sustituto(t.kind);

                //Los que no tienen sustituto (caracter desconocido, comentario sin cerrar) se descartan
                if(sustituto < 0)
                    continue;

                //Se marca antes de cambiar el tipo (se_traga_delimitadores revisa el tipo original)
                if(se_traga_delimitadores(t))
                    ultimo_tragon = t;

                t.kind = sustituto;
            }

            boolean sustituido = (t.kind != original);

            //Un identificador mal formado (7abc) ya esta en la tabla de errores, no va a la de simbolos
            if(t.kind == ParserConstants.ID && !sustituido)
                simbolos.registrar(t);

            if(ver_tokens && t.kind != ParserConstants.EOF)
                System.out.printf("%-15s %-18s L%d C%d%s%n", Parser.nombre_token(original), t.image, t.beginLine, t.beginColumn, sustituido ? "   (el parser lo recibe como " + Parser.nombre_token(t.kind) + ")" : "");

            entregados++;

            return t;
        }
    }
}