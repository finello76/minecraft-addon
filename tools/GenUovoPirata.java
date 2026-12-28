import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * L'uovo del pirata (16x16): bandana rossa, benda sull'occhio, barba e maglia a righe.
 * Si lancia dalla cartella del progetto: java tools/GenUovoPirata.java
 * (la pelle dei pirati si dipinge da sola nel gioco: vedi persona/Aspetto.java)
 */
public class GenUovoPirata {
	static final String[] UOVO = {
		"................",
		"................",
		"......RRRR......",
		".....RRrRRR.....",
		"....RRRRRRrR....",
		"....RrRRRRRRR...",
		"...ssssssssssR..",
		"...PPPNNNNNP.R..",
		"...PPOPPNNPP....",
		"...PPPPPNNPP....",
		"...BBBBBBBBB....",
		"...BBBmmmBBB....",
		"...WBBBBBBBW....",
		"....WWWWWWW.....",
		".....TTTTT......",
		"................" };

	public static void main(String[] args) throws Exception {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int c = switch (UOVO[y].charAt(x)) {
					case 'R' -> 0xFFC82328;
					case 'r' -> 0xFFF0D0D0;
					case 's' -> 0xFF8E1A1E;
					case 'P' -> x > 8 ? 0xFFD7A57D : 0xFFF0C4A0;
					case 'N' -> 0xFF161418;
					case 'O' -> 0xFF281E1E;
					case 'B' -> (x + y) % 3 == 0 ? 0xFF38230F : 0xFF462D19;
					case 'm' -> 0xFFB44646;
					case 'W' -> 0xFFECE4D0;
					case 'T' -> 0xFF23377A;
					default -> 0;
				};
				img.setRGB(x, y, c);
			}
		}
		ImageIO.write(img, "png", new File("src/main/resources/assets/superpistoni/textures/item/uovo_pirata.png"));
	}
}
