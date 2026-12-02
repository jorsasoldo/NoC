import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

//Abre los CSV de la matriz predictiva (matriz_predictiva.csv y first_follow.csv) en Microsoft Excel
//Si Excel no esta disponible usa la aplicacion predeterminada para .csv, y si tampoco hay, avisa la ruta
public class Visor_csv
{
    private static boolean es_windows()
    {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private static boolean es_mac()
    {
        return System.getProperty("os.name", "").toLowerCase().contains("mac");
    }

    //Abre todos los archivos indicados. Nunca lanza excepcion: si algo falla lo explica y sigue
    public static void abrir_en_excel(String... rutas)
    {
        List<File> archivos = new ArrayList<>();

        for(String ruta : rutas)
        {
            File f = new File(ruta).getAbsoluteFile();

            if(f.isFile())
                archivos.add(f);
        }

        if(archivos.isEmpty())
            return;

        System.out.println();
        System.out.println("=== VISUALIZACION DE LA MATRIZ ===");

        if(abrir_con_excel(archivos))
        {
            System.out.println("Abierto en Microsoft Excel.");
            return;
        }

        System.out.println("No se pudo abrir Microsoft Excel.");
        abrir_con_el_predeterminado(archivos);
    }

    //Excel registra su ruta en Windows (App Paths), asi se sabe si esta instalado sin lanzar ventanas de error
    private static boolean excel_instalado_en_windows()
    {
        String[] claves = {
                "HKLM\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\App Paths\\excel.exe",
                "HKCU\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\App Paths\\excel.exe"
        };

        for(String clave : claves)
        {
            try
            {
                ProcessBuilder pb = new ProcessBuilder("reg", "query", clave);

                pb.redirectErrorStream(true);
                pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);

                Process p = pb.start();

                if(p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0)
                    return true;
            }

            catch(IOException e)
            {
                //no se pudo consultar el registro: se intenta abrir Excel de todos modos
                return true;
            }

            catch(InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        return false;
    }

    private static boolean abrir_con_excel(List<File> archivos)
    {
        List<String> comando = new ArrayList<>();

        if(es_windows())
        {
            if(!excel_instalado_en_windows())
                return false;

            //start "" excel "<a>" "<b>": el "" es el titulo de ventana que start exige antes de un programa
            comando.add("cmd");
            comando.add("/c");
            comando.add("start");
            comando.add("");
            comando.add("excel");
        }

        else if(es_mac())
        {
            comando.add("open");
            comando.add("-a");
            comando.add("Microsoft Excel");
        }

        else
            return false;   //Excel no existe en Linux

        for(File f : archivos)
            comando.add(f.getAbsolutePath());

        try
        {
            ProcessBuilder pb = new ProcessBuilder(comando);

            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);

            Process p = pb.start();

            //Si el proceso sigue vivo despues de unos segundos, Excel ya esta abierto
            if(!p.waitFor(3, TimeUnit.SECONDS))
                return true;

            return p.exitValue() == 0;
        }

        catch(IOException e)
        {
            return false;
        }

        catch(InterruptedException e)
        {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static void abrir_con_el_predeterminado(List<File> archivos)
    {
        boolean abierto = false;

        try
        {
            if(Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN))
            {
                for(File f : archivos)
                    Desktop.getDesktop().open(f);

                abierto = true;
            }
        }

        catch(IOException | RuntimeException e)
        {
            //se cae al aviso manual
        }

        if(abierto)
        {
            System.out.println("Abierto con la aplicacion predeterminada.");
            return;
        }

        System.out.println("Abre manualmente con Excel:");

        for(File f : archivos)
            System.out.println("    " + f.getAbsolutePath());
    }
}