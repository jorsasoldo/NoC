// Precedencia: debe leerse como  a + (b * c)
@var: int r1 = a + b * c;

// Asociatividad izquierda: (a - b) - c
@var: int r2 = a - b - c;

// Precedencia mixta: ((a + (b * c)) < d) & (e | f)  ->  | es el nivel mas bajo
@var: boolean r3 = a + b * c < d & e | f;

// Parentesis: (a + b) * c
@var: int r4 = (a + b) * c;

// Unarios
@var: int r5 = -a * !b;

// Llamadas dentro de expresiones
@var: int r6 = @tools->add(1, 2 * 3) + sumar(x, y) / 2;

// Dangling else: el @else se asocia al @if mas cercano (cond2)
@if cond1
{
    @if cond2
    {
        @tools->puts("a");
    }
    @else
    {
        @tools->puts("b");
    }
}

// Este @else pertenece al @if exterior (cond3)
@if cond3
{
    @if cond4
    {
        @tools->puts("c");
    }
}
@else
{
    @tools->puts("d");
}

// @if sin else seguido de otra sentencia
@if cond5
{
    @tools->puts("e");
}
@var: int fin = 0;
