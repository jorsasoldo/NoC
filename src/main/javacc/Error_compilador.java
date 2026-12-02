//Un error del analisis: lexico, sintactico o interno del analizador
public class Error_compilador
{
    public final String fase;        //LEXICO, SINTACTICO o INTERNO
    public final String codigo;      //LEX-xx, SIN-xx, INT-xx
    public final String descripcion;
    public final String lexema;
    public final int linea;
    public final int columna;

    public Error_compilador(String fase, String codigo, String descripcion, String lexema, int linea, int columna)
    {
        this.fase = fase;
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.lexema = lexema;
        this.linea = linea;
        this.columna = columna;
    }
}