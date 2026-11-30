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
				PrintWriter pw = new PrintWriter(new OutputStreamWriter(s.getOutputStream(),"UTF-8"),true)) // Con true se hace por defecto el salto de linea desde de enviar algo por el output
		{
			System.out.println("Conectado al servidor.\n");
			String linea = bf.readLine();
			System.out.println(linea);
			
			String nombre = teclado.nextLine();
			pw.println(nombre);

			while ((linea = bf.readLine()) != null){
				System.out.println(linea);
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
