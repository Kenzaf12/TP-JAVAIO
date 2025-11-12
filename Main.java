import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        String base = "workspace";
        createStructure(base);
        List<Produit> produits = importStock(base);
        writeVentes(base);
        appendVenteUtf8(base, "BK001", 3, 660.0);
        copyPhoto(base);
        createIndex(base, produits);
        seekByRef(base, "BK003");
        serializeProducts(base, produits);
        deserializeProducts(base);
    }

    public static void createStructure(String base) {
        String[] dirs = {
                base,
                base + "/data",
                base + "/data/photos",
                base + "/logs",
                base + "/tmp"
        };
        for (String d : dirs) {
            File f = new File(d);
            f.mkdirs();
            System.out.println(f.getAbsolutePath() + " | Existe: " + f.exists() + " | Type: " + (f.isDirectory() ? "Dossier" : "Fichier"));
        }
    }

    public static List<Produit> importStock(String base) {
        List<Produit> produits = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(
                        new FileInputStream(base + "/data/stock_initial.csv"), StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            double total = 0;
            while ((line = br.readLine()) != null) {
                if (header) { header = false; continue; }
                String[] t = line.split(";");
                Produit p = new Produit(t[0], t[1], Double.parseDouble(t[2]), Integer.parseInt(t[3]));
                produits.add(p);
                total += p.getPrix() * p.getQte();
            }
            System.out.println("Produits importés: " + produits.size());
            System.out.println("Valorisation totale: " + total);
        } catch (Exception e) {
            logError("importStock", e.getMessage());
        }
        return produits;
    }

    public static void writeVentes(String base) {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(
                        new FileOutputStream(base + "/data/ventes.txt"), StandardCharsets.UTF_8))) {
            bw.write(LocalDateTime.now() + ";BK002;2;361.00");
            bw.newLine();
        } catch (IOException e) {
            logError("writeVentes BufferedWriter", e.getMessage());
        }

        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(
                        new FileOutputStream(base + "/data/ventes.txt", true), StandardCharsets.UTF_8), true)) {
            pw.println();
            pw.printf("%s;%s;%d;%.2f", LocalDateTime.now(), "BK003", 1, 199.90);
        } catch (Exception e) {
            logError("writeVentes PrintWriter", e.getMessage());
        }
    }

    public static void appendVenteUtf8(String base, String ref, int qte, double montant) {
        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(
                        new FileOutputStream(base + "/data/ventes.txt", true), StandardCharsets.UTF_8), true)) {
            pw.printf("%n%s;%s;%d;%.2f", LocalDateTime.now(), ref, qte, montant);
        } catch (Exception e) {
            logError("appendVenteUtf8", e.getMessage());
        }
    }

    public static void copyPhoto(String base) {
        File dummy = new File("dummy.bin");
        try (FileOutputStream fos = new FileOutputStream(dummy)) {
            byte[] random = new byte[5000];
            for (int i = 0; i < random.length; i++) random[i] = (byte) (Math.random() * 256);
            fos.write(random);
        } catch (IOException e) {
            logError("createDummy", e.getMessage());
        }

        long before = dummy.length();
        try (InputStream in = new FileInputStream(dummy);
             OutputStream out = new FileOutputStream(base + "/data/photos/BK001.jpg")) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        } catch (IOException e) {
            logError("copyPhoto", e.getMessage());
        }
        File copied = new File(base + "/data/photos/BK001.jpg");
        System.out.println("Taille avant: " + before + " | Après: " + copied.length());
    }

    public static void createIndex(String base, List<Produit> produits) {
        try (RandomAccessFile raf = new RandomAccessFile(base + "/data/index.dat", "rw")) {
            for (Produit p : produits) {
                raf.writeUTF(p.getRef());
                raf.writeLong(p.getRef().hashCode());
            }
        } catch (IOException e) {
            logError("createIndex", e.getMessage());
        }
    }

    public static void seekByRef(String base, String refCherche) {
        try (RandomAccessFile raf = new RandomAccessFile(base + "/data/index.dat", "r")) {
            while (raf.getFilePointer() < raf.length()) {
                String ref = raf.readUTF();
                long pos = raf.readLong();
                if (ref.equals(refCherche)) {
                    System.out.println("Position trouvée pour " + refCherche + " : " + pos);
                    return;
                }
            }
        } catch (IOException e) {
            logError("seekByRef", e.getMessage());
        }
    }

    public static void serializeProducts(String base, List<Produit> produits) {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(base + "/data/produits.ser"))) {
            oos.writeObject(produits);
        } catch (IOException e) {
            logError("serialize", e.getMessage());
        }
    }

    public static void deserializeProducts(String base) {
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(base + "/data/produits.ser"))) {
            List<Produit> loaded = (List<Produit>) ois.readObject();
            System.out.println("Taille après désérialisation: " + loaded.size());
            System.out.println("Premier: " + loaded.get(0));
            System.out.println("Dernier: " + loaded.get(loaded.size() - 1));
        } catch (Exception e) {
            logError("deserialize", e.getMessage());
        }
    }

    public static void logError(String operation, String message) {
        try (BufferedWriter log = new BufferedWriter(
                new FileWriter("workspace/logs/app.log", true))) {
            log.write(LocalDateTime.now() + " - " + operation + " - Erreur: " + message);
            log.newLine();
        } catch (IOException e) {
            System.err.println("Log failed: " + e.getMessage());
        }
    }
}
