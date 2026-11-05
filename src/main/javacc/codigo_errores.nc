@var: int num = 5;

@if num = 5
{
    @tools->puts("Es un 5");
}

@else
{
    @tools->printf("El numero es {num}");
}

@var: float num2 = 5.66.7;
@var: float nump = 3.:
@var: int 4te = 4;
@var: char aa = '';
@var: char bb = 'bbbbbbbbb';
@var: char cc = 'c;
@var: string = "aaaaa;

@var: int alto = 999999999999999999999999999999;

@switch num2
{
    case 5.66:
        @tools->printf("El numero es {num2}");

    default:
        @tools->puts("No existe el numero");
}

@var: string text = "Hola";

@for @var: int i = 0; i < 5; i++
{
    @tools->printf("{text}");
}

#xd

@var: boolean brinca = true;

@while brinca
{
    @tools->puts("salta);

    brinca = false;
}

@var: int mult1 = 2;
@var: int mult2 = 3;

@do
{
    @var: int res = @tools->mult(mult1, mult2);
}@while res > 8;

@const: char a = 'a';

/* comentario */
@func: boolean fun
{
    @if num1 >= 6
    {
        return true;
    }

    @else
    {
        return false;
    }

}

@if num2 <= 6
{
    @tools->puts("Hola");
}

@else
{
    @tools->puts("Adios");
}

@if num1 == 5
{
    @tools->puts("Hola otra vez");
}

@else
{
    @tools->puts("Adios otra vez");
}

@if num2 != 7
{
    @tools->puts("A");
}

@else
{
    @tools->puts("B");
}

//operaciones
@var: int res2 = @tools->add(10, 2);

@var: int res3 = @tools->subs(2, 2);

@var: int res4 = @tools->div(4, 2);

/* uwu
uuuuuuuuuuuuuuuuuuuuuuu
