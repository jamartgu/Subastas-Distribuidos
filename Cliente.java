import java.io.*;
import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Scanner;

public class Cliente {
	
	public static void main(String[] args) {
		
		final int PUERTO=5555; 
		
		try(Socket s = new Socket("localhost", PUERTO);
				Scanner teclado = new Scanner(System.in);
				BufferedReader bf = new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
				PrintWriter pw = new PrintWriter(new OutputStreamWriter(s.getOutputStream(),"UTF-8"),true)) // Con true se hace por defecto el flush
		{
			System.out.println("Conectado al servidor.\n");
			String linea = bf.readLine();
			System.out.println(linea);
			
			String nombre = teclado.nextLine();
			pw.println(nombre);
			
			Thread th = new Thread(new Runnable() {
					@Override
					public void run() {
						// Se encarga de esuchar todo lo que le envia el servidor. Que sea un hilo secundario, de escucha
						try {
							String escucha;
							while ((escucha = bf.readLine()) != null){
								System.out.println(escucha);
							}
							System.out.println("La subasta ha terminado, escribe salir para terminar.");
						    } catch (IOException e) {
							System.out.println("Desconectado del servidor.");
						}
				}			
			});
			th.start();
			
			// El hilo del main es el encargado de enviar las pujas que haga al servidor
			while(true){
				String entrada = teclado.nextLine();
				if(entrada.equalsIgnoreCase("salir")) {
					break;
				}
				pw.println(entrada);
			}
			
			
		} catch (UnknownHostException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

}
