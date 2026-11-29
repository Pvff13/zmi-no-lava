package com.zminolava;

import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.events.PreMapLoad;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The lava floor tiles in the Ourania altar cave are left undrawn by the game; the lava
 * you see is scenery placed on top of them (the surface, its edges and the bubbles).
 * This removes that scenery while the map loads, before the GPU uploads the scene.
 */
@PluginDescriptor(
	name = "ZMI No Lava",
	description = "Hides the lava in the Ourania (ZMI) altar cave",
	tags = {"zmi", "ourania", "lava", "runecraft", "hide"}
)
public class ZmiNoLavaPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(ZmiNoLavaPlugin.class);

	/** Ourania altar cave map regions. */
	private static final Set<Integer> CAVE_REGIONS = Set.of(12119, 12120);

	/** Lava surface (25076), lava edges (25061-25075) and lava bubbles (29632, 29633). */
	private static final Set<Integer> LAVA_OBJECTS = Set.of(
		25061, 25062, 25063, 25064, 25065, 25066, 25067, 25068, 25069, 25070,
		25071, 25072, 25073, 25074, 25075, 25076,
		29632, 29633
	);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Override
	protected void startUp()
	{
		reloadScene();
	}

	@Override
	protected void shutDown()
	{
		// Reload the map so the lava comes back
		reloadScene();
	}

	private void reloadScene()
	{
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN && inCave(client.getTopLevelWorldView().getScene()))
			{
				client.setGameState(GameState.LOADING);
			}
		});
	}

	@Subscribe
	public void onPreMapLoad(PreMapLoad e)
	{
		Scene scene = e.getScene();
		if (!inCave(scene))
		{
			return;
		}

		int removed = 0;
		for (Tile[][] plane : scene.getTiles())
		{
			for (Tile[] column : plane)
			{
				for (Tile tile : column)
				{
					if (tile == null)
					{
						continue;
					}
					if (isLava(tile.getGroundObject()))
					{
						tile.setGroundObject(null);
						removed++;
					}
					GameObject[] objects = tile.getGameObjects();
					if (objects == null)
					{
						continue;
					}
					for (GameObject g : objects)
					{
						if (isLava(g))
						{
							scene.removeGameObject(g);
							removed++;
						}
					}
				}
			}
		}
		log.debug("Removed {} lava objects", removed);
	}

	private static boolean isLava(TileObject o)
	{
		return o != null && LAVA_OBJECTS.contains(o.getId());
	}

	private static boolean inCave(Scene scene)
	{
		if (scene == null || scene.getMapRegions() == null)
		{
			return false;
		}
		for (int r : scene.getMapRegions())
		{
			if (CAVE_REGIONS.contains(r))
			{
				return true;
			}
		}
		return false;
	}
}
