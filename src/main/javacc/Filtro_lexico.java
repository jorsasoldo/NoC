//Descarta los tokens de error (los registra) y registra los ID en la tabla de simbolos
public class Filtro_lexico extends ParserTokenManager
{
    private final Tabla_errores errores;
    private final Tabla_simbolos simbolos;
    private final boolean ver_tokens;

    public Filtro_lexico(SimpleCharStream stream, Tabla_errores errores, Tabla_simbolos simbolos, boolean ver_tokens)
    {
        super(stream);

        this.errores = errores;
        this.simbolos = simbolos;
        this.ver_tokens = ver_tokens;

        if(ver_tokens)
            System.out.printf("%-15s %-18s %s%n", "TOKEN", "LEXEMA", "POSICION");
    }

    @Override
    public Token getNextToken()
    {
        while(true)
        {
            Token t = super.getNextToken();

            //Un token de error se registra y no llega al parser (incluye enteros fuera de rango)
            if(t.kind != ParserConstants.EOF && errores.procesar(t))
                continue;

            if(t.kind == ParserConstants.ID)
                simbolos.registrar(t);

            if(ver_tokens && t.kind != ParserConstants.EOF)
                System.out.printf("%-15s %-18s L%d C%d%n", Parser.nombre_token(t.kind), t.image, t.beginLine, t.beginColumn);

            return t;
        }
    }
}