package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.noosa.Group;
import com.watabou.noosa.NoosaScript;
import com.watabou.glscripts.Script;
import com.watabou.glwrap.Quad;

/**
 * 真正的 3D 地牢网格渲染：地板/天花板/墙体都是带 UV 的三角面。
 */
public class FirstPerson3DView extends Group {

	private static final float WALL_HEIGHT = 20f;
	private static final float EYE_HEIGHT = 1.6f;
	private static final int ATLAS_COLS = 16;
	private static final int ATLAS_ROWS = 16;

	private final ModelBatch batch;
	private final Environment environment;
	private final PerspectiveCamera camera;
	private ModelInstance instance;
	private boolean failed;

	public FirstPerson3DView() {
		batch = new ModelBatch();
		camera = new PerspectiveCamera(67f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		camera.near = 0.05f;
		camera.far = 100f;

		environment = new Environment();
		environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.85f, 0.85f, 0.85f, 1f));
		environment.add(new DirectionalLight().set(0.8f, 0.8f, 0.8f, -0.4f, -1f, -0.25f));

		rebuild();
	}

	public void rebuild() {
		if (instance != null) {
			instance.model.dispose();
		}
		instance = new ModelInstance(buildLevelModel());
	}

	public void updateView(float tileX, float tileY, float yaw, float pitch) {
		camera.viewportWidth = Gdx.graphics.getWidth();
		camera.viewportHeight = Gdx.graphics.getHeight();
		camera.position.set(tileX + 0.5f, EYE_HEIGHT, tileY + 0.5f);
		double cy = Math.cos(yaw);
		double sy = Math.sin(yaw);
		double cp = Math.cos(pitch);
		double sp = Math.sin(pitch);
		camera.direction.set((float) (cy * cp), (float) -sp, (float) (sy * cp));
		camera.up.set(0f, 1f, 0f);
		camera.update();
	}

	public void renderWorld() {
		if (Gdx.gl == null || failed) {
			return;
		}
		try {
			int sw = Gdx.graphics.getWidth();
			int sh = Gdx.graphics.getHeight();
			camera.viewportWidth = sw;
			camera.viewportHeight = sh;
			camera.update();
			Gdx.gl.glViewport(0, 0, sw, sh);
			Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
			Gdx.gl.glDepthMask(true);
			Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
			Gdx.gl.glClearDepthf(1f);
			Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
			Gdx.gl.glDisable(GL20.GL_BLEND);
			batch.begin(camera);
			batch.render(instance, environment);
			batch.end();
			Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
			Gdx.gl.glEnable(GL20.GL_BLEND);
			Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
			com.watabou.glwrap.Texture.clear();
			Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
			Gdx.gl.glDisable(GL20.GL_CULL_FACE);
			Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);

			// ModelBatch leaves its VBO/element buffer and shader bound. Noosa's 2D
			// renderer uses client-side vertex arrays plus its own index buffer and
			// shader, so restore that state before the HUD is drawn.
			Gdx.gl.glBindBuffer(GL20.GL_ARRAY_BUFFER, 0);
			Gdx.gl.glBindBuffer(GL20.GL_ELEMENT_ARRAY_BUFFER, 0);
			for (int i = 0; i < 16; i++) {
				Gdx.gl.glDisableVertexAttribArray(i);
			}
			Quad.bindIndices();
			Script.unuse();
			NoosaScript.get().use();
		} catch (Throwable t) {
			failed = true;
			t.printStackTrace();
			Gdx.app.error("FirstPerson3D", "3D draw failed", t);
		}
	}

	public boolean failed() {
		return failed;
	}

	private Model buildLevelModel() {
		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		FloatArray vertices = new FloatArray();
		IntArray indices = new IntArray();
		FloatArray wallVertices = new FloatArray();
		IntArray wallIndices = new IntArray();

		Texture texture = null;
		Texture wallTexture = null;
		String tex = Dungeon.level.tilesTex();
		if (tex != null) {
			texture = new Texture(Gdx.files.internal(tex));
			texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

			// 单独复制一张墙砖，垂直方向 Repeat，避免 20 格高墙被整张拉伸
			Pixmap atlas = new Pixmap(Gdx.files.internal(tex));
			int tx = (DungeonTileSheet.FLOOR % ATLAS_COLS) * 16;
			int ty = (DungeonTileSheet.FLOOR / ATLAS_COLS) * 16;
			Pixmap tile = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
			tile.drawPixmap(atlas, 0, 0, tx, ty, 16, 16);
			wallTexture = new Texture(tile);
			wallTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
			wallTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
			atlas.dispose();
			tile.dispose();
		}

		for (int z = 0; z < height; z++) {
			for (int x = 0; x < width; x++) {
				int cell = x + z * width;
				boolean solid = Dungeon.level.solid[cell];
				if (!solid) {
					int floorTile = DungeonTileSheet.FLOOR;
					if (Dungeon.level.map[cell] == Terrain.GRASS) {
						floorTile = DungeonTileSheet.GRASS;
					} else if (Dungeon.level.map[cell] == Terrain.ENTRANCE
							|| Dungeon.level.map[cell] == Terrain.ENTRANCE_SP) {
						floorTile = DungeonTileSheet.ENTRANCE;
					} else if (Dungeon.level.map[cell] == Terrain.EXIT) {
						floorTile = DungeonTileSheet.EXIT;
					}
					if (Dungeon.level.pit[cell]) {
						floorTile = DungeonTileSheet.CHASM;
					}
					int terrain = Dungeon.level.map[cell];
					boolean upStair = terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP;
					boolean downStair = terrain == Terrain.EXIT;
					if (upStair || downStair) {
						// 上楼梯向上、下楼梯向下，分别生成真正的台阶
						addStair(vertices, indices, x, z, floorTile, upStair);
					} else if (Dungeon.level.pit[cell]) {
						// 虚空/深坑：不再铺平地，挖出可见的坑壁和坑底
						addPit(vertices, indices, x, z);
					} else {
						addFloor(vertices, indices, x, z, floorTile);
					}
				}
				// wall faces where a solid tile touches empty space
				if (solid) {
					int wallTile = DungeonTileSheet.FLAT_WALL;
					int tile = Dungeon.level.map[cell];
					if (tile == Terrain.WALL_DECO) {
						wallTile = DungeonTileSheet.FLAT_WALL_DECO;
					} else if (tile == Terrain.DOOR || tile == Terrain.OPEN_DOOR
							|| tile == Terrain.LOCKED_DOOR || tile == Terrain.CRYSTAL_DOOR) {
						// 门使用门图块，配合 3D 材质的 alpha 混合显示
						wallTile = DungeonTileSheet.FLAT_DOOR;
					} else if (tile == Terrain.LOCKED_EXIT) {
						wallTile = DungeonTileSheet.LOCKED_EXIT;
					} else if (tile == Terrain.UNLOCKED_EXIT) {
						wallTile = DungeonTileSheet.UNLOCKED_EXIT;
					}
					if (z > 0 && !Dungeon.level.solid[cell - width]) {
						addWall(wallVertices, wallIndices, x, z, 0, wallTile);
					}
					if (z < height - 1 && !Dungeon.level.solid[cell + width]) {
						addWall(wallVertices, wallIndices, x, z, 1, wallTile);
					}
					if (x > 0 && !Dungeon.level.solid[cell - 1]) {
						addWall(wallVertices, wallIndices, x, z, 2, wallTile);
					}
					if (x < width - 1 && !Dungeon.level.solid[cell + 1]) {
						addWall(wallVertices, wallIndices, x, z, 3, wallTile);
					}
				}
			}
		}

		// 地图外圈补一圈墙，防止边缘漏出虚空
		for (int x = 0; x < width; x++) {
			addWall(wallVertices, wallIndices, x, 0, 0, DungeonTileSheet.FLAT_WALL);
			addWall(wallVertices, wallIndices, x, height - 1, 1, DungeonTileSheet.FLAT_WALL);
		}
		for (int z = 0; z < height; z++) {
			addWall(wallVertices, wallIndices, 0, z, 2, DungeonTileSheet.FLAT_WALL);
			addWall(wallVertices, wallIndices, width - 1, z, 3, DungeonTileSheet.FLAT_WALL);
		}

		Mesh floorMesh = new Mesh(true, vertices.size / 8, indices.size,
				new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
				new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"),
				new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0"));
		floorMesh.setVertices(vertices.toArray());
		floorMesh.setIndices(toShortArray(indices));

		Mesh wallMesh = new Mesh(true, wallVertices.size / 8, wallIndices.size,
				new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
				new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"),
				new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0"));
		wallMesh.setVertices(wallVertices.toArray());
		wallMesh.setIndices(toShortArray(wallIndices));

		Material floorMaterial = new Material(
				texture == null ? ColorAttribute.createDiffuse(Color.GRAY) : TextureAttribute.createDiffuse(texture),
				ColorAttribute.createDiffuse(Color.WHITE),
				IntAttribute.createCullFace(GL20.GL_NONE));
		Material wallMaterial = new Material(
				wallTexture == null ? ColorAttribute.createDiffuse(Color.GRAY) : TextureAttribute.createDiffuse(wallTexture),
				ColorAttribute.createDiffuse(Color.WHITE),
				IntAttribute.createCullFace(GL20.GL_NONE));

		Model model = new Model();
		model.materials.add(floorMaterial);
		model.materials.add(wallMaterial);
		model.meshes.add(floorMesh);
		model.meshes.add(wallMesh);
		MeshPart floorPart = new MeshPart("floor", floorMesh, 0, indices.size, GL20.GL_TRIANGLES);
		MeshPart wallPart = new MeshPart("wall", wallMesh, 0, wallIndices.size, GL20.GL_TRIANGLES);
		model.meshParts.add(floorPart);
		model.meshParts.add(wallPart);
		Node floorNode = new Node();
		floorNode.id = "floor";
		floorNode.parts.add(new NodePart(floorPart, floorMaterial));
		model.nodes.add(floorNode);
		Node wallNode = new Node();
		wallNode.id = "wall";
		wallNode.parts.add(new NodePart(wallPart, wallMaterial));
		model.nodes.add(wallNode);
		model.manageDisposable(floorMesh);
		model.manageDisposable(wallMesh);
		if (texture != null) model.manageDisposable(texture);
		if (wallTexture != null) model.manageDisposable(wallTexture);
		return model;
	}

	private void addFloor(FloatArray v, IntArray i, int x, int z, int tile) {
		float u0 = (tile % ATLAS_COLS) / (float) ATLAS_COLS;
		float v0 = (tile / ATLAS_COLS) / (float) ATLAS_ROWS;
		float u1 = u0 + 1f / ATLAS_COLS;
		float v1 = v0 + 1f / ATLAS_ROWS;
		int base = v.size / 8;
		addVertex(v, x, 0, z, 0, 1, 0, u0, v0);
		addVertex(v, x, 0, z + 1, 0, 1, 0, u0, v1);
		addVertex(v, x + 1, 0, z + 1, 0, 1, 0, u1, v1);
		addVertex(v, x + 1, 0, z, 0, 1, 0, u1, v0);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
	}

	private void addCeiling(FloatArray v, IntArray i, int x, int z, int tile) {
		float u0 = (tile % ATLAS_COLS) / (float) ATLAS_COLS;
		float v0 = (tile / ATLAS_COLS) / (float) ATLAS_ROWS;
		float u1 = u0 + 1f / ATLAS_COLS;
		float v1 = v0 + 1f / ATLAS_ROWS;
		int base = v.size / 8;
		addVertex(v, x, WALL_HEIGHT, z, 0, -1, 0, u0, v0);
		addVertex(v, x + 1, WALL_HEIGHT, z, 0, -1, 0, u1, v0);
		addVertex(v, x + 1, WALL_HEIGHT, z + 1, 0, -1, 0, u1, v1);
		addVertex(v, x, WALL_HEIGHT, z + 1, 0, -1, 0, u0, v1);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
	}

	private void addStair(FloatArray v, IntArray i, int x, int z, int tile, boolean up) {
		float u0 = (tile % ATLAS_COLS) / (float) ATLAS_COLS;
		float v0 = (tile / ATLAS_COLS) / (float) ATLAS_ROWS;
		float u1 = u0 + 1f / ATLAS_COLS;
		float v1 = v0 + 1f / ATLAS_ROWS;
		float dir = up ? 1f : -1f;
		for (int k = 0; k < 5; k++) {
			float y = dir * 0.16f * (k + 1);
			float z0 = z + 0.10f + k * 0.16f;
			float z1 = z0 + 0.16f;
			float x0 = x + 0.08f, x1 = x + 0.92f;
			int base = v.size / 8;
			// 踏面
			addVertex(v, x0, y, z0, 0, 1, 0, u0, v0);
			addVertex(v, x1, y, z0, 0, 1, 0, u1, v0);
			addVertex(v, x1, y, z1, 0, 1, 0, u1, v1);
			addVertex(v, x0, y, z1, 0, 1, 0, u0, v1);
			i.add(base); i.add(base + 1); i.add(base + 2);
			i.add(base); i.add(base + 2); i.add(base + 3);
			// 立面
			base = v.size / 8;
			addVertex(v, x0, y - dir * 0.16f, z1, 0, 0, 1, u0, v1);
			addVertex(v, x1, y - dir * 0.16f, z1, 0, 0, 1, u1, v1);
			addVertex(v, x1, y, z1, 0, 0, 1, u1, v0);
			addVertex(v, x0, y, z1, 0, 0, 1, u0, v0);
			i.add(base); i.add(base + 1); i.add(base + 2);
			i.add(base); i.add(base + 2); i.add(base + 3);
		}
	}

	private void addPit(FloatArray v, IntArray i, int x, int z) {
		float depth = -1.2f;
		int top = DungeonTileSheet.FLAT_WALL;
		float u0 = (top % ATLAS_COLS) / (float) ATLAS_COLS;
		float v0 = (top / ATLAS_COLS) / (float) ATLAS_ROWS;
		float u1 = u0 + 1f / ATLAS_COLS;
		float v1 = v0 + 1f / ATLAS_ROWS;
		float x0 = x, x1 = x + 1, z0 = z, z1 = z + 1;
		// 坑底
		int base = v.size / 8;
		addVertex(v, x0, depth, z0, 0, 1, 0, u0, v0);
		addVertex(v, x1, depth, z0, 0, 1, 0, u1, v0);
		addVertex(v, x1, depth, z1, 0, 1, 0, u1, v1);
		addVertex(v, x0, depth, z1, 0, 1, 0, u0, v1);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
		// 四面坑壁
		base = v.size / 8;
		addVertex(v, x0, depth, z0, 0, 0, -1, u0, v1);
		addVertex(v, x1, depth, z0, 0, 0, -1, u1, v1);
		addVertex(v, x1, 0, z0, 0, 0, -1, u1, v0);
		addVertex(v, x0, 0, z0, 0, 0, -1, u0, v0);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);

		// 南壁
		base = v.size / 8;
		addVertex(v, x0, depth, z1, 0, 0, 1, u0, v1);
		addVertex(v, x0, 0, z1, 0, 0, 1, u0, v0);
		addVertex(v, x1, 0, z1, 0, 0, 1, u1, v0);
		addVertex(v, x1, depth, z1, 0, 0, 1, u1, v1);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
		// 西壁
		base = v.size / 8;
		addVertex(v, x0, depth, z0, -1, 0, 0, u0, v1);
		addVertex(v, x0, 0, z0, -1, 0, 0, u0, v0);
		addVertex(v, x0, 0, z1, -1, 0, 0, u1, v0);
		addVertex(v, x0, depth, z1, -1, 0, 0, u1, v1);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
		// 东壁
		base = v.size / 8;
		addVertex(v, x1, depth, z0, 1, 0, 0, u0, v1);
		addVertex(v, x1, depth, z1, 1, 0, 0, u1, v1);
		addVertex(v, x1, 0, z1, 1, 0, 0, u1, v0);
		addVertex(v, x1, 0, z0, 1, 0, 0, u0, v0);
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
	}

	private void addWall(FloatArray v, IntArray i, int x, int z, int side, int tile) {
		float u0 = 0f;
		float u1 = 1f;
		float v0 = 0f;
		float v1 = WALL_HEIGHT;
		int base = v.size / 8;
		float x0 = x, x1 = x + 1, z0 = z, z1 = z + 1;
		if (side == 0) {
			addVertex(v, x0, 0, z0, 0, 0, -1, u0, v1);
			addVertex(v, x1, 0, z0, 0, 0, -1, u1, v1);
			addVertex(v, x1, WALL_HEIGHT, z0, 0, 0, -1, u1, v0);
			addVertex(v, x0, WALL_HEIGHT, z0, 0, 0, -1, u0, v0);
		} else if (side == 1) {
			addVertex(v, x0, 0, z1, 0, 0, 1, u0, v1);
			addVertex(v, x0, WALL_HEIGHT, z1, 0, 0, 1, u0, v0);
			addVertex(v, x1, WALL_HEIGHT, z1, 0, 0, 1, u1, v0);
			addVertex(v, x1, 0, z1, 0, 0, 1, u1, v1);
		} else if (side == 2) {
			addVertex(v, x0, 0, z0, -1, 0, 0, u0, v1);
			addVertex(v, x0, WALL_HEIGHT, z0, -1, 0, 0, u0, v0);
			addVertex(v, x0, WALL_HEIGHT, z1, -1, 0, 0, u1, v0);
			addVertex(v, x0, 0, z1, -1, 0, 0, u1, v1);
		} else {
			addVertex(v, x1, 0, z0, 1, 0, 0, u0, v1);
			addVertex(v, x1, 0, z1, 1, 0, 0, u1, v1);
			addVertex(v, x1, WALL_HEIGHT, z1, 1, 0, 0, u1, v0);
			addVertex(v, x1, WALL_HEIGHT, z0, 1, 0, 0, u0, v0);
		}
		i.add(base); i.add(base + 1); i.add(base + 2);
		i.add(base); i.add(base + 2); i.add(base + 3);
	}

	private short[] toShortArray(IntArray src) {
		short[] out = new short[src.size];
		for (int i = 0; i < src.size; i++) {
			out[i] = (short) src.get(i);
		}
		return out;
	}

	private void addVertex(FloatArray v, float x, float y, float z,
			float nx, float ny, float nz, float u, float w) {
		v.add(x); v.add(y); v.add(z);
		v.add(nx); v.add(ny); v.add(nz);
		v.add(u); v.add(w);
	}
}
