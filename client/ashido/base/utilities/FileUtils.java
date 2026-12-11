package client.ashido.base.utilities;

import java.io.File;
import java.io.IOException;

import net.minecraft.client.Minecraft;

public class FileUtils 
{
    public static void createDirectory(String path, String name) {
        File file = new File(path + name);
        if(!file.exists()) 
           file.mkdirs();
     }

     public static void createFile(String path, String name, String extension) {
        File file = new File(path + name + extension);
        if(!file.exists()) 
        {
           System.out.println("Created " + file.getName() + " in " + file.getAbsolutePath());

           try {
              file.createNewFile();
           } catch (IOException e) {
              e.printStackTrace();
           }
        } else 
           System.out.println(file.getName() + " already exists!");
     }
     
     public static void createFile(File file) {
    	 File f1le = file;
         if(!f1le.exists()) 
         {
            System.out.println("Created " + f1le.getName() + " in " + f1le.getAbsolutePath());

            try {
               f1le.createNewFile();
            } catch (IOException e) {
               e.printStackTrace();
            }
         } else 
            System.out.println(f1le.getName() + " already exists!");
      }
}
