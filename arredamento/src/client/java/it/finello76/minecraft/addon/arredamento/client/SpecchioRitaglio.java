package it.finello76.minecraft.addon.arredamento.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Ritaglia i riflessi sul vetro dello specchio: tutto quello che una figura riflessa disegnerebbe fuori dal vetro (sul
 * muro, sulla cornice, sopra il lavandino...) viene tagliato via, come in uno specchio vero dove vedi solo il pezzo che ci
 * sta dentro.
 * <p>
 * Il taglio e' fatto sui poligoni: quattro piani che passano per l'occhio di chi guarda e per i quattro bordi del vetro.
 * Ogni quadrato dei modelli che attraversa un piano viene accorciato li'.
 */
final class SpecchioRitaglio {
	private SpecchioRitaglio() {
	}

	/**
	 * I quattro piani di taglio {nx, ny, nz, d} (dentro dove n·p + d >= 0), per l'occhio e i quattro angoli del vetro (in
	 * giro), tutti nelle stesse coordinate dei vertici.
	 */
	static float[][] piani(Vector3f occhio, Vector3f[] angoli) {
		Vector3f centro = new Vector3f();
		for (Vector3f a : angoli) {
			centro.add(a);
		}
		centro.div(angoli.length);
		float[][] piani = new float[angoli.length][];
		for (int i = 0; i < angoli.length; i++) {
			Vector3f a = new Vector3f(angoli[i]).sub(occhio);
			Vector3f b = new Vector3f(angoli[(i + 1) % angoli.length]).sub(occhio);
			Vector3f n = a.cross(b).normalize();
			float d = -n.dot(occhio);
			if (n.dot(centro) + d < 0) {
				n.negate();
				d = -d;
			}
			piani[i] = new float[] { n.x, n.y, n.z, d };
		}
		return piani;
	}

	/**
	 * Un raccoglitore che passa a quello vero solo i modelli e gli oggetti in mano, ritagliati; tutto il resto (ombre,
	 * nomi, fiamme, guinzagli...) nel riflesso non si disegna.
	 */
	static SubmitNodeCollector raccoglitore(SubmitNodeCollector vero, float[][] piani) {
		return avvolgi(SubmitNodeCollector.class, vero, piani);
	}

	private static <T extends OrderedSubmitNodeCollector> T avvolgi(Class<T> tipo, OrderedSubmitNodeCollector vero, float[][] piani) {
		InvocationHandler gestore = (proxy, metodo, args) -> {
			try {
				String nome = metodo.getName();
				if (metodo.getDeclaringClass() == Object.class) {
					return metodo.invoke(vero, args);
				}
				if (nome.equals("order")) {
					return avvolgi(OrderedSubmitNodeCollector.class, (OrderedSubmitNodeCollector) metodo.invoke(vero, args), piani);
				}
				if (metodo.isDefault()) {
					// le scorciatoie di Minecraft richiamano i metodi veri qui sotto; quelle di altri mod vanno dritte
					return metodo.getDeclaringClass().getName().startsWith("net.minecraft.")
						? InvocationHandler.invokeDefault(proxy, metodo, args) : metodo.invoke(vero, args);
				}
				if (nome.equals("submitModel")) {
					args[7] = new Taglio(piani, (UvMapping) args[7]);
					args[8] = 0;
					return metodo.invoke(vero, args);
				}
				if (nome.equals("submitItem")) {
					oggetto(vero, piani, (PoseStack) args[0], (int) args[2], (int) args[3], (int[]) args[5], (ItemQuads) args[6]);
				}
				return null;
			} catch (InvocationTargetException e) {
				throw e.getCause();
			}
		};
		return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] { tipo }, gestore));
	}

	/** Un oggetto in mano (o in testa): i suoi quadrati, divisi per tipo di disegno, passano dal ritaglio. */
	private static void oggetto(OrderedSubmitNodeCollector vero, float[][] piani, PoseStack pose, int luce, int overlay, int[] tinte, ItemQuads quadrati) {
		Map<RenderType, List<BakedQuad>> perTipo = new LinkedHashMap<>();
		for (BakedQuad q : quadrati.all()) {
			perTipo.computeIfAbsent(q.materialInfo().itemRenderType(), k -> new ArrayList<>()).add(q);
		}
		perTipo.forEach((tipo, lista) -> vero.submitCustomGeometry(pose, tipo, (p, buffer) -> {
			Ritagliatore r = new Ritagliatore(buffer, piani);
			QuadInstance istanza = new QuadInstance();
			istanza.setLightCoords(luce);
			istanza.setOverlayCoords(overlay);
			for (BakedQuad q : lista) {
				int strato = q.materialInfo().tintIndex();
				istanza.setColor(strato >= 0 && strato < tinte.length ? tinte[strato] : -1);
				r.putBakedQuad(p, q, istanza);
			}
		}));
	}

	/** Si infila al posto della "mappa UV" del modello: e' il punto in cui Minecraft ci lascia avvolgere il buffer. */
	private record Taglio(float[][] piani, @Nullable UvMapping dentro) implements UvMapping {
		@Override
		public float getU(float offset) {
			return dentro == null ? offset : dentro.getU(offset);
		}

		@Override
		public float getV(float offset) {
			return dentro == null ? offset : dentro.getV(offset);
		}

		@Override
		public VertexConsumer wrap(VertexConsumer buffer) {
			return new Ritagliatore(dentro == null ? buffer : dentro.wrap(buffer), piani);
		}
	}

	/** Riceve i quadrati (4 vertici alla volta), li taglia sui piani e passa avanti quello che resta. */
	private static final class Ritagliatore implements VertexConsumer {
		private final VertexConsumer dentro;
		private final float[][] piani;
		/** x, y, z, u, v dei vertici del quadrato in arrivo. */
		private final float[][] quadrato = new float[4][];
		private int n;

		Ritagliatore(VertexConsumer dentro, float[][] piani) {
			this.dentro = dentro;
			this.piani = piani;
		}

		@Override
		public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int luce, float nx, float ny, float nz) {
			quadrato[n++] = new float[] { x, y, z, u, v };
			if (n < 4) {
				return;
			}
			n = 0;
			List<float[]> poligono = List.of(quadrato[0], quadrato[1], quadrato[2], quadrato[3]);
			for (float[] piano : piani) {
				poligono = taglia(poligono, piano);
				if (poligono.size() < 3) {
					return;
				}
			}
			// a ventaglio, sempre quattro vertici alla volta (l'ultimo ripetuto se avanza un triangolo)
			for (int i = 1; i < poligono.size() - 1; i += 2) {
				manda(poligono.get(0), color, overlay, luce, nx, ny, nz);
				manda(poligono.get(i), color, overlay, luce, nx, ny, nz);
				manda(poligono.get(i + 1), color, overlay, luce, nx, ny, nz);
				manda(poligono.get(Math.min(i + 2, poligono.size() - 1)), color, overlay, luce, nx, ny, nz);
			}
		}

		private void manda(float[] p, int color, int overlay, int luce, float nx, float ny, float nz) {
			dentro.addVertex(p[0], p[1], p[2], color, p[3], p[4], overlay, luce, nx, ny, nz);
		}

		private static float distanza(float[] p, float[] piano) {
			return p[0] * piano[0] + p[1] * piano[1] + p[2] * piano[2] + piano[3];
		}

		private static List<float[]> taglia(List<float[]> poligono, float[] piano) {
			boolean tuttiDentro = true;
			for (float[] p : poligono) {
				tuttiDentro &= distanza(p, piano) >= 0;
			}
			if (tuttiDentro) {
				return poligono;
			}
			List<float[]> fuori = new ArrayList<>(poligono.size() + 2);
			for (int i = 0; i < poligono.size(); i++) {
				float[] a = poligono.get(i), b = poligono.get((i + 1) % poligono.size());
				float da = distanza(a, piano), db = distanza(b, piano);
				if (da >= 0) {
					fuori.add(a);
				}
				if (da >= 0 != db >= 0) {
					float k = da / (da - db);
					float[] m = new float[5];
					for (int j = 0; j < 5; j++) {
						m[j] = a[j] + (b[j] - a[j]) * k;
					}
					fuori.add(m);
				}
			}
			return fuori;
		}

		// I modelli e gli oggetti mandano i vertici tutti interi (metodo sopra); i vertici "a pezzi" qui non servono.
		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int color) {
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			return this;
		}
	}
}
