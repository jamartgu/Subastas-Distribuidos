import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class Servidor{
    public static final int PUERTO = 5555;
    private static final String rutaFicheroXML = "Subasta.xml"; 
    public static final int NUMEROJUGADORES = 4;
    
    public static void main(String[] args) {
    	
 
    	ExecutorService pool = Executors.newCachedThreadPool();
    	Subasta subasta;
        //Este Map tiene el contenido del contenedor.
    	List<Map<String, Integer>> contenedores = new ArrayList<>();

        try(ServerSocket ss = new ServerSocket(PUERTO)){
            while(true){
                try {

                    List<Socket> listaJugadores = new ArrayList<>();    
                    System.out.println("Servidor iniciado, esperando jugadores\n");
                    while(listaJugadores.size() < NUMEROJUGADORES){
                        Socket s = ss.accept();
                        listaJugadores.add(s);
                        System.out.println("Cliente "+listaJugadores.size()+ " conectado");
                        int faltan = NUMEROJUGADORES - listaJugadores.size();
                        if (faltan > 0) {
                            avisar(s, "Esperando a " + faltan + " jugador(es) más para empezar la subasta...");
                        }
                    }
                    
                	//Leemos el XML 
                    try{
                        contenedores = leerXML(rutaFicheroXML);
                    } catch(Exception e){
                        System.out.println("Error al leer el fichero, comprueba formato y ruta.");
                    }
                    
                    if (!contenedores.isEmpty()){
                        subasta = new Subasta(listaJugadores, contenedores);
                        pool.execute(subasta);
                    } else {
                        // Por si falla el contenedor
                        for (Socket s : listaJugadores) {
                            avisar(s, "Error del servidor al cargar el contenedor. Subasta cancelada.");
                            s.close();
                        }
                    }
                    
                	
                }catch(IOException e) {
                	e.printStackTrace();
                }
            }

        } catch(IOException e){
            e.printStackTrace();
            pool.shutdown();
        } 
    }

    // Manda un mensaje al jugador sin cerrar el socket (lo usará después AtenderJugador)
    private static void avisar(Socket s, String mensaje) throws IOException {
        PrintWriter pw = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
        pw.println(mensaje);
    }

    //Creamos función para leer el XML:

    /*ESTRUCTURA DEL XML (un único elemento raíz con varios contenedores):
    <Contenedores>
        <Contenedor>
            <Objeto>
                <Nombre>Taladro</Nombre>
                <Valor>150</Valor>
            </Objeto>
            ...
        </Contenedor>
        <Contenedor>
            ...
        </Contenedor>
    </Contenedores>
    */
    
    
    // Devuelve la lista de contenedores del XML 
    private static List<Map<String, Integer>> leerXML(String rutaXML) {
    	List<Map<String, Integer>> contenedores = new ArrayList<>();

        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(new File(rutaXML));

            NodeList nodosContenedor = doc.getElementsByTagName("Contenedor");
            for (int i = 0; i < nodosContenedor.getLength(); i++) {
                Element elemContenedor = (Element) nodosContenedor.item(i);
                Map<String, Integer> contenedor = new LinkedHashMap<>(); // Usamos LinkedHashMap para mantener el orden de los objetos

                NodeList objetos = elemContenedor.getElementsByTagName("Objeto");
                for (int j = 0; j < objetos.getLength(); j++) {
                    Element objeto = (Element) objetos.item(j);

                    String nombre = objeto.getElementsByTagName("Nombre").item(0).getTextContent().trim();
                    String valorS = objeto.getElementsByTagName("Valor").item(0).getTextContent().trim();
                    contenedor.put(nombre, Integer.parseInt(valorS));
                }

                if (!contenedor.isEmpty()) {
                    contenedores.add(contenedor);
                }
            }
        } catch (Exception e) {
            System.out.println("Error al importar el documento: " + e.getMessage());
            contenedores.clear(); // Si el XML está mal, no empezamos una subasta a medias
        }

        return contenedores;
    }
}