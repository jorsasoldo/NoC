
@var: int base = 1;

//ERRORES LEXICOS

//LEX-01: caracter no reconocido (el lexer lo descarta y sigue)
@var: int lex01a = 1 #;
@var: int lex01b = 2 $;
@var: int lex01c = 3 ?;
@var: int lex01d = 4 ^;
@var: int lex01e = 5 ~;

//LEX-02: cadena sin cerrar (llega hasta el fin de linea)
@var: string lex02a = "sin cerrar;
@var: string lex02b = "otra sin cerrar con {llaves} y (parentesis);

//LEX-03: numero mal formado (punto sin decimales, punto sin entero, dos o mas puntos)
@var: float lex03a = 3.;
@var: float lex03b = .5;
@var: float lex03c = 3.4.5;
@var: float lex03d = 1.2.3.4;

//LEX-04: identificador que empieza con digito
@var: int 4te = 4;
@var: int 9abc = 9;
@var: int 7_x = 7;
@var: float 2.5kg = 2.5;

//LEX-05: char vacio o con mas de un caracter
@var: char lex05a = '';
@var: char lex05b = 'ab';
@var: char lex05c = 'palabra larga';

//LEX-06: char sin cerrar (llega hasta el fin de linea)
@var: char lex06a = 'c;
@var: char lex06b = 'x y z (;

//ERROR SEMANTICO

//SEM-01: entero fuera del rango de 32 bits
@var: int sem01a = 2147483648;
@var: int sem01b = 99999999999999999999999999;
@var: int sem01c = -2147483649;  //limite inferior: minimo -2147483648
@const: int sem01d = 4294967296;

//ERRORES SINTACTICOS

//SIN-01: falta ';' al final de la sentencia
@var: int sin01a = 5
@tools->puts("sin punto y coma")
base = base + 1
@return base
@do
{
    base = 2;
}
@while base > 5

//SIN-02: '=' (asignacion) donde va una comparacion '=='
@if base = 5
{
    @tools->puts("deberia ser ==");
}

@else
{
    @tools->puts("este @else se salta junto con su @if");
}

@while base = 0
{
    @break;
}

// SIN-03: falta '@' antes de una palabra reservada
var: int sin03a = 1;
if base == 1
{
    @tools->puts("if sin arroba");
}

while base < 3
{
    base = base + 1;
}

tools->puts("tools sin arroba");
return base;

// SIN-04: llaves ('}' sobrante, falta '{' y, al final del archivo, falta '}')
}

@if base == 1
    @tools->puts("falta la llave de apertura del bloque");

@func: int sin_llave(int a)
    @return a;

// SIN-05: falta ')'
@tools->puts("falta cerrar";
@var: int sin05a = (1 + 2;
base = sumar(1, 2;
@func: int sin05b(int a, int b
{
    @return a;
}

//SIN-06: se esperaba una expresion
@var: int sin06a = ;
@var: int sin06c = * 3;
@var: int sin06d = @tools->add(1, );
@if
{
    @tools->puts("if sin condicion");
}

//SIN-07: se esperaba un identificador
@var: int = 5;
@const: string = "texto";
@func: int
{
    @return 1;
}

//SIN-00: cualquier otro error (mensaje generico "se esperaba: ...")
@var: x = 5;                            // falta el tipo de dato
@var int sin00b = 5;                    // falta ':'
@tools->mult 2, 3;                      // falta '('
@tools->(1, 2);                         // falta el nombre de la funcion de tools
@tools puts("hola");                    // falta '->'
@tools->potencia(2, 3);                 // funcion que no existe en tools

@else
{
    @tools->puts("@else huerfano");
}

@do
{
    base = 1;
}
@tools->puts("falta el @while del @do");

@func: int sin00c(int a, ) { @return a; }    // parametro sin tipo ni nombre
@func: sin00d() { @return 1; }               // falta el tipo de retorno
@func int sin00e() { @return 1; }            // falta ':'
@switch base { case : @break; }              // case sin literal
@switch base { case 1 @break; }              // case sin ':'
@switch base { @tools->puts("x"); }          // sentencia suelta dentro del switch
base 5;                                      // identificador sin '=' ni '('
@@ ;                                         // doble arroba
@var: int sep_ok = 1;
;                                            // ';' suelto
5 + 3;                                       // sentencia que empieza con un literal
@case 1:                                     // case con arroba
@var: int fin_ok = 1;

//Ultimo bloque (juntos porque ambos terminan el archivo):
//SIN-04 por falta de '}' al llegar al fin de archivo
//LEX-08 por comentario de bloque sin cerrar (llega hasta el fin del archivo)
@func: int sin_cerrar(int a)
{
    @var: int interno = a + 1;
    @while interno < 10
    {
        interno = interno + 1;
    /* este comentario nunca se cierra
       y se traga todo lo que sigue hasta el fin del archivo
