
//1. CONSTANTES: @const, tipos, literales, ':' '=' ';' y signo '-'

@const: int LIMITE = 2147483647;
@const: int MINIMO = -2147483648;       // valido gracias al '-' delante
@const: float PI = 3.14159;
@const: char INICIAL = 'A';
@const: char SALTO = '\n';              // char con secuencia de escape
@const: string SALUDO = "Hola \"mundo\" /* esto no es comentario */";
@const: boolean DEPURAR = false;


//2. VARIABLES: @var con y sin inicializacion, los 5 tipos de dato

@var: int contador = 0;
@var: int total;                        // inicializacion opcional
@var: float promedio = 0.5;
@var: float grande = 99999999999;       // entero grande: valido en contexto float
@var: boolean activo = true;
@var: char letra = 'z';
@var: string mensaje = "Sistema listo";
@var: int _temporal1 = 7;               // identificador con '_' y digito

//3. FUNCIONES: @func, parametros, ',' '(' ')' y @return

@func: int sumar(int a, int b)
{
    @return a + b;
}

@func: int restar(int a, int b)
{
    @return a - b;
}

@func: int multiplicar(int a, int b)
{
    @return a * b;
}

@func: int dividir(int a, int b)
{
    @return a / b;
}

//los 5 tipos de dato como parametros
@func: boolean validar(int n, float f, boolean b, char c, string s)
{
    @return b & n > 0;
}

//'@return' sin valor y funcion sin parametros ni parentesis
@func: int sin_retorno()
{
    @return;
}

@func: boolean siempre_verdadero
{
    @return true;
}

@func: boolean es_par(int n)
{
    @return n - n / 2 * 2 == 0;
}

//@if / @else dentro de una funcion, '!' y parentesis
@func: int absoluto(int n)
{
    @if n < 0
    {
        @return -n;
    }

    @else
    {
        @return n;
    }
}

@func: int factorial(int n)
{
    @var: int resultado = 1;
    @var: int k = 1;

    @while k <= n
    {
        resultado = resultado * k;
        k = k + 1;
    }

    @return resultado;
}

//4. ASIGNACIONES Y LLAMADAS A FUNCIONES DEL USUARIO

contador = sumar(contador, 1);
contador = contador + 1 * 2 - 3 / 1;
total = (contador + 4) * (contador - 1);
total = multiplicar(2, 3) + dividir(10, 2) - restar(9, 4);
sin_retorno();  //llamada como sentencia
activo = !activo;
activo = !(contador == 0);
promedio = 2.75;
letra = 'q';
mensaje = "otro mensaje";


//5. LIBRERIA tools: ->  add subs mult div printf puts

@tools->puts("Inicio del programa");
@tools->printf("El contador vale {contador}");
@tools->add(1, 2);
@tools->subs(5, 3);
@tools->mult(4, 6);
@tools->div(8, 2);

@var: int r_add = @tools->add(10, 2);
@var: int r_subs = @tools->subs(2, 2);
@var: int r_mult = @tools->mult(r_add, r_subs);
@var: int r_div = @tools->div(r_mult + 8, 2);
@var: int anidado = @tools->add(@tools->mult(2, 3), @tools->div(10, 5)) * 2;

//6. CONDICIONALES: @if / @else y operadores  == != < > <= >=  & | !

@if contador == 5
{
    @tools->puts("es cinco");
}

@else
{
    @tools->puts("no es cinco");
}

@if contador != 0 & contador < 100
{
    @tools->puts("entre 1 y 99");
}

@if contador > 10 | contador >= 3
{
    @tools->puts("mayor o igual");
}

@if !activo | contador <= 2
{
    @tools->puts("inactivo o pequeno");
}

@if (contador >= 1) & (contador <= 10) | !DEPURAR
{
    @tools->puts("condicion compuesta");
}

//@if sin @else, y @else que se asocia al @if mas cercano
@if activo
{
    @if validar(1, 2.5, true, 'c', "s")
    {
        @tools->puts("a");
    }

    @else
    {
        @tools->puts("b");
    }
}

@else
{
    @tools->puts("c");
}

//7. @switch / case / default / @break  con todos los tipos de literal

@switch contador
{
    case 1:
        @tools->puts("uno");
        @break;

    case 2:
    case 3:  //case sin sentencias
        @tools->puts("dos o tres");
        @break;

    case 2.5:
        @tools->puts("decimal");
        @break;

    case 'a':
        @tools->puts("caracter");
        @break;

    case "texto":
        @tools->puts("cadena");
        @break;

    case true:
        @tools->puts("booleano verdadero");
        @break;

    case false:
        @tools->puts("booleano falso");
        @break;

    default:
        @tools->puts("ningun caso");
}

// switch sin default y sin casos
@switch letra
{
    case 'z':
        @tools->puts("z");
}

@switch activo
{
}

//8. CICLOS: @for (++ , -- , '=')  @while  @do ... @while

@for @var: int i = 0; i < 5; i++
{
    @tools->printf("i = {i}");
}

@for contador = 10; contador > 0; contador--
{
    @tools->printf("cuenta regresiva {contador}");
}

@for @var: float f = 0.5; f < 3.5; f = f + 0.5
{
    @tools->printf("f = {f}");
}

@while activo & contador < 20
{
    contador = contador + 5;

    @if contador == 15
    {
        @break;
    }
}

@while contador > 100
{
    @break;
}

@do
{
    contador = contador - 1;
    @tools->puts("repite");
}
@while contador > 0;

@do
{
    @var: int res = @tools->mult(2, 3);
}@while res > 8;

//ciclos anidados
@for @var: int x = 0; x < 3; x++
{
    @for @var: int y = 3; y > 0; y--
    {
        @while y != x
        {
            @break;
        }
    }
}

//9. USO FINAL: expresiones con todos los niveles de precedencia

@var: int calculo = 1 + 2 * 3 - 4 / 2;
@var: boolean logico = 1 + 2 * 3 < 10 & !(2 > 3) | false;
@var: int fact = factorial(5) + absoluto(-3);
@var: boolean par = es_par(4) & siempre_verdadero();
@var: string fin = "Fin del programa";

@tools->puts("Fin del programa");
