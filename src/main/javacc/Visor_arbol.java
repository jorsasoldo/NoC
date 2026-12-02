import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

//Convierte el .mmd del arbol de derivacion en un SVG con mermaid-cli (mmdc) y lo abre en Microsoft Edge
//
//Equivale a ejecutar, en la carpeta del .mmd:
//    mmdc -i codigo_funcional.nc.mmd -o arbol.svg -c mermaid-config.json
//
//Requisito (una sola vez, necesita internet):  npm install -g @mermaid-js/mermaid-cli
//Despues funciona sin conexion
public class Visor_arbol
{
    private static final String CONFIG = "mermaid-config.json";
    private static final String SALIDA = "arbol.svg";
    private static final int SEGUNDOS_MAX = 300;

    //Mermaid limita por defecto el texto a 50000 caracteres y las aristas a 500: un arbol grande los pasa.
    //useMaxWidth=false hace que el SVG salga con su tamano real (con scroll y zoom en el navegador)
    //en lugar de encogerse para caber en el ancho de la ventana
    private static final String CONFIG_JSON =
            "{\n" +
                    "  \"maxTextSize\": 1000000,\n" +
                    "  \"maxEdges\": 10000,\n" +
                    "  \"flowchart\": { \"useMaxWidth\": false }\n" +
                    "}\n";

    private static boolean es_windows()
    {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private static boolean es_mac()
    {
        return System.getProperty("os.name", "").toLowerCase().contains("mac");
    }

    //Genera arbol.svg junto al .mmd y lo abre. Nunca lanza excepcion: si algo falla lo explica y sigue
    public static void generar_y_abrir(String ruta_mmd)
    {
        File mmd = new File(ruta_mmd).getAbsoluteFile();
        File carpeta = mmd.getParentFile();
        File config = new File(carpeta, CONFIG);
        File svg = new File(carpeta, SALIDA);

        System.out.println();
        System.out.println("=== VISUALIZACION DEL ARBOL ===");

        try
        {
            Files.write(config.toPath(), CONFIG_JSON.getBytes(StandardCharsets.UTF_8));
        }

        catch(IOException e)
        {
            System.out.println("No se pudo escribir " + CONFIG + ": " + e.getMessage());
            return;
        }

        //Si falla la conversion no se debe abrir un SVG viejo de otro analisis
        svg.delete();

        //Se corre dentro de la carpeta del .mmd con nombres relativos (sin espacios que romperian el comando)
        List<String> comando = new ArrayList<>();

        if(es_windows())
        {
            //mmdc en Windows es mmdc.cmd, y solo cmd lo resuelve
            comando.add("cmd");
            comando.add("/c");
        }

        comando.add("mmdc");
        comando.add("-i");
        comando.add(mmd.getName());
        comando.add("-o");
        comando.add(SALIDA);
        comando.add("-c");
        comando.add(CONFIG);

        System.out.println("Ejecutando: mmdc -i " + mmd.getName() + " -o " + SALIDA + " -c " + CONFIG);
        System.out.println("(con arboles grandes puede tardar un poco)");

        boolean ok = ejecutar(comando, carpeta, SEGUNDOS_MAX);

        if(!ok || !svg.isFile())
        {
            System.out.println();
            System.out.println("No se pudo generar el SVG. El archivo .mmd si se guardo: " + mmd.getPath());
            System.out.println("Si mermaid-cli no esta instalado, instalalo una vez (requiere Node.js e internet):");
            System.out.println("    npm install -g @mermaid-js/mermaid-cli");
            return;
        }

        System.out.println("SVG generado: " + svg.getPath());

        if(!abrir_en_edge(svg))
            abrir_con_el_predeterminado(svg);
    }

    //Corre un comando mostrando su salida en la consola; true si termino bien (codigo 0) dentro del tiempo
    private static boolean ejecutar(List<String> comando, File carpeta, int segundos)
    {
        try
        {
            ProcessBuilder pb = new ProcessBuilder(comando);

            pb.directory(carpeta);
            pb.inheritIO();

            Process p = pb.start();

            if(!p.waitFor(segundos, TimeUnit.SECONDS))
            {
                p.destroyForcibly();
                System.out.println("mmdc tardo mas de " + segundos + " segundos y se cancelo.");
                return false;
            }

            return p.exitValue() == 0;
        }

        catch(IOException e)
        {
            System.out.println("No se pudo ejecutar mmdc: " + e.getMessage());
            return false;
        }

        catch(InterruptedException e)
        {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean abrir_en_edge(File svg)
    {
        String ruta = svg.getAbsolutePath();
        List<String> comando = new ArrayList<>();

        if(es_windows())
        {
            //start "" msedge "<ruta>": el "" es el titulo de la ventana que start exige antes de un programa
            comando.add("cmd");
            comando.add("/c");
            comando.add("start");
            comando.add("");
            comando.add("msedge");
            comando.add(ruta);
        }

        else if(es_mac())
        {
            comando.add("open");
            comando.add("-a");
            comando.add("Microsoft Edge");
            comando.add(ruta);
        }

        else
        {
            comando.add("microsoft-edge");
            comando.add(ruta);
        }

        try
        {
            ProcessBuilder pb = new ProcessBuilder(comando);

            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);

            Process p = pb.start();

            //Si Edge no estaba abierto el proceso puede quedarse vivo: se da por abierto. Si salio rapido con error, no
            if(!p.waitFor(3, TimeUnit.SECONDS))
            {
                System.out.println("Abierto en Microsoft Edge.");
                return true;
            }

            if(p.exitValue() == 0)
            {
                System.out.println("Abierto en Microsoft Edge.");
                return true;
            }
        }

        catch(IOException e)
        {
            //Edge no esta instalado o no esta en el PATH: se prueba con el navegador predeterminado
        }

        catch(InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }

        System.out.println("No se pudo abrir Microsoft Edge.");
        return false;
    }

    private static void abrir_con_el_predeterminado(File svg)
    {
        try
        {
            if(Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN))
            {
                Desktop.getDesktop().open(svg);
                System.out.println("Abierto con la aplicacion predeterminada.");
                return;
            }
        }

        catch(IOException | RuntimeException e)
        {
            //se cae al aviso manual
        }

        System.out.println("Abre manualmente el archivo: " + svg.getAbsolutePath());
    }
}