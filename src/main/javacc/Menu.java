import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class Menu
{
    private static Scanner entrada;
    private static String archivo;

    public static void main(String[] args)
    {
        entrada = new Scanner(System.in);

        if(args.length > 0)
        {
            String candidato = limpiar(args[0]);

            if(existe(candidato))
                archivo = candidato;

            else
                System.out.println("No se encontro el archivo: " + candidato);
        }

        while(true)
        {
            mostrar_menu();

            String opcion = leer("Opcion: ");

            //null = se cerro la entrada (Ctrl+D / Ctrl+Z)
            if(opcion == null)
                break;

            opcion = opcion.trim();

            if(opcion.equals("0"))
                break;

            switch(opcion)
            {
                case "1":
                    ejecutar();
                    break;

                case "2":
                    ejecutar("-tokens");
                    break;

                case "3":
                    ejecutar("-arbol");
                    break;

                case "4":
                    ejecutar("-matriz");
                    break;

                case "5":
                    ejecutar("-traza");
                    break;

                case "6":
                    ejecutar("-tokens", "-arbol", "-matriz", "-traza");
                    break;

                case "7":
                    combinar();
                    break;

                case "8":
                    ver_archivo();
                    break;

                case "9":
                    elegir_archivo();
                    break;

                default:
                    System.out.println("Opcion no valida.");
            }
        }

        System.out.println("Hasta luego.");
    }

    private static void mostrar_menu()
    {
        System.out.println();
        System.out.println("==================================================================");
        System.out.println("   ANALIZADOR LEXICO Y SINTACTICO - NoC");
        System.out.println("==================================================================");
        System.out.println(" Archivo actual: " + (archivo == null ? "(ninguno)" : archivo));
        System.out.println("------------------------------------------------------------------");
        System.out.println(" 1. Analizar codigo (errores lexicos/sintacticos y tabla de simbolos)");
        System.out.println(" 2. Analizar y ver la lista de tokens");
        System.out.println(" 3. Analizar y ver el arbol de derivacion (guarda .mmd, genera arbol.svg y abre Edge)");
        System.out.println(" 4. Analizar y ver la matriz predictiva LL(1) (guarda los .csv y los abre en Excel)");
        System.out.println(" 5. Analizar y ver la traza del analisis LL(1)");
        System.out.println(" 6. Todo: tokens + arbol + matriz + traza");
        System.out.println(" 7. Combinar opciones a gusto");
        System.out.println(" 8. Ver el contenido del archivo (con numero de linea)");
        System.out.println(" 9. Cambiar de archivo");
        System.out.println(" 0. Salir");
        System.out.println("------------------------------------------------------------------");
    }

    //Corre el Parser sobre el archivo actual con las opciones indicadas (-tokens, -arbol, -matriz, -traza)
    private static void ejecutar(String... opciones)
    {
        if(!hay_archivo())
            return;

        List<String> args = new ArrayList<>();

        args.add(archivo);
        args.addAll(Arrays.asList(opciones));

        System.out.println();
        System.out.println(">>> Analizando " + archivo + (opciones.length > 0 ? " " + String.join(" ", opciones) : ""));
        System.out.println();

        try
        {
            Parser.main(args.toArray(new String[0]));
        }

        catch(Exception e)
        {
            System.out.println("No se pudo completar el analisis: " + e);
        }

        pausa();
    }

    private static void combinar()
    {
        if(!hay_archivo())
            return;

        System.out.println("Que quieres ver ademas del analisis normal?");
        System.out.println("  t = tokens   a = arbol   m = matriz   r = traza");

        String letras = leer("Letras (ejemplo: ta): ");

        if(letras == null)
            return;

        letras = letras.toLowerCase();

        List<String> opciones = new ArrayList<>();

        if(letras.indexOf('t') >= 0)
            opciones.add("-tokens");

        if(letras.indexOf('a') >= 0)
            opciones.add("-arbol");

        if(letras.indexOf('m') >= 0)
            opciones.add("-matriz");

        if(letras.indexOf('r') >= 0)
            opciones.add("-traza");

        ejecutar(opciones.toArray(new String[0]));
    }

    private static void ver_archivo()
    {
        if(!hay_archivo())
            return;

        System.out.println();
        System.out.println(">>> " + archivo);
        System.out.println();

        try(BufferedReader lector = new BufferedReader(new FileReader(archivo)))
        {
            String linea;
            int n = 1;

            while((linea = lector.readLine()) != null)
                System.out.printf("%4d | %s%n", n++, linea);
        }

        catch(Exception e)
        {
            System.out.println("No se pudo leer el archivo: " + e);
        }

        pausa();
    }

    //Lista los .nc de la carpeta actual para elegir uno, o permite escribir una ruta
    private static void elegir_archivo()
    {
        File[] encontrados = new File(".").listFiles((d, nombre) -> nombre.endsWith(".nc"));
        List<String> lista = new ArrayList<>();

        if(encontrados != null)
            for(File f : encontrados)
                lista.add(f.getName());

        java.util.Collections.sort(lista);

        System.out.println();

        if(lista.isEmpty())
            System.out.println("No hay archivos .nc en la carpeta actual.");

        else
        {
            System.out.println("Archivos .nc en la carpeta actual:");

            for(int i = 0; i < lista.size(); i++)
                System.out.printf("  %2d. %s%n", i + 1, lista.get(i));
        }

        String respuesta = leer("Numero de la lista o ruta del archivo (Enter para cancelar): ");

        if(respuesta == null || respuesta.trim().isEmpty())
            return;

        respuesta = limpiar(respuesta);

        String elegido = respuesta;

        try
        {
            int n = Integer.parseInt(respuesta);

            if(n >= 1 && n <= lista.size())
                elegido = lista.get(n - 1);
        }

        catch(NumberFormatException e)
        {
            //no era un numero: se toma como ruta
        }

        if(existe(elegido))
        {
            archivo = elegido;
            System.out.println("Archivo seleccionado: " + archivo);
        }

        else
            System.out.println("No se encontro el archivo: " + elegido);
    }

    //Si no hay archivo elegido lo pide; devuelve false si el usuario no eligio ninguno
    private static boolean hay_archivo()
    {
        if(archivo == null)
        {
            System.out.println("Primero elige un archivo.");
            elegir_archivo();
        }

        return archivo != null;
    }

    private static boolean existe(String ruta)
    {
        File f = new File(ruta);

        return f.isFile();
    }

    //Quita comillas y espacios (al arrastrar un archivo a la consola suele traer comillas)
    private static String limpiar(String texto)
    {
        String t = texto.trim();

        if(t.length() >= 2 && t.startsWith("\"") && t.endsWith("\""))
            t = t.substring(1, t.length() - 1);

        return t;
    }

    private static String leer(String mensaje)
    {
        System.out.print(mensaje);
        System.out.flush();

        return entrada.hasNextLine() ? entrada.nextLine() : null;
    }

    private static void pausa()
    {
        System.out.println();
        leer("Presiona Enter para volver al menu...");
    }
}