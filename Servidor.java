import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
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
    private static final String rutaFicheroXML = "C:\\Users\\Usuario\\OneDrive\\Documentos\\Carrera\\Distribuidos\\Subastas-Distribuidos\\Contenedor.xml"; //Escribe tu ruta
    public static final int NUMEROJUGADORES = 2;
    
    public static void main(String[] args) {
    	
    	// Primero tendriamos que leer el XML de trasteros, almacenar los objetos en una List<Trastero> y pasarselo a Subasta 
        //NO ^^^ porque si lo hacemos así, para cargar un trastero nuevo tendrías que reiniciar el servidor. Mejor leer el XML cada vez que se crea una subasta.
    	
    	ExecutorService pool = Executors.newCachedThreadPool();
    	Subasta subasta;
        //Este Map tiene el contenido del contenedor.
        Map<String, Integer> listaObjetos = new HashMap<>();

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
                        listaObjetos = leerXML(rutaFicheroXML);
                    } catch(Exception e){
                        System.out.println("Error al leer el fichero, comprueba formato y ruta.");
                    }
                    
                    if (!listaObjetos.isEmpty()){
                        //Se lo mandamos a subasta
                        subasta = new Subasta(listaJugadores, listaObjetos); 
                        pool.execute(subasta);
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

    /*ESTRUCTURA DEL XML: 
        <Contenedor>
            <Objeto>
                <Nombre>Taladro</Nombre>
                <Valor>150</Valor>
            </Objeto>
            <Objeto>
                <Nombre>Nevera</Nombre>
                <Valor>220</Valor>
            </Objeto>
        </Contenedor>
    */

    private static Map<String, Integer> leerXML(String rutaXML) {
        Map<String, Integer> listaObjetos = new HashMap<>();

        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(new File(rutaXML));

            NodeList objetos = doc.getElementsByTagName("Objeto");
            for (int i = 0; i < objetos.getLength(); i++) {
                Element objeto = (Element) objetos.item(i);

                String nombre = objeto.getElementsByTagName("Nombre").item(0).getTextContent().trim();
                String valorS = objeto.getElementsByTagName("Valor").item(0).getTextContent().trim();
                Integer valor = Integer.parseInt(valorS);

                listaObjetos.put(nombre, valor);
            }
        } catch (Exception e) {
            System.out.println("Error al importar el documento: " + e.getMessage());
            e.printStackTrace();
        }

        return listaObjetos;
    }
}