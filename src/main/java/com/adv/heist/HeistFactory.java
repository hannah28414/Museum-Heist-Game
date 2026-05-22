package com.adv.heist;

import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.EntityFactory;
import com.almasb.fxgl.entity.SpawnData;
import com.almasb.fxgl.entity.Spawns;
import com.almasb.fxgl.entity.components.CollidableComponent;
import com.almasb.fxgl.entity.component.Component;
import com.almasb.fxgl.physics.BoundingShape;
import com.almasb.fxgl.physics.HitBox;
import com.almasb.fxgl.physics.PhysicsComponent;
import com.almasb.fxgl.physics.box2d.dynamics.BodyType;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import static com.almasb.fxgl.dsl.FXGL.*;

public class HeistFactory implements EntityFactory {

    @Spawns("Player_Spawn")
    public Entity newPlayer(SpawnData data) {
        PhysicsComponent physics = new PhysicsComponent();
        physics.setBodyType(BodyType.DYNAMIC);

        return entityBuilder(data)
                .type(HeistType.PLAYER)
                .bbox(new HitBox(BoundingShape.box(30, 30)))
                .with(new CollidableComponent(true))
                .with(physics)
                .with(new Component() {
                    @Override
                    public void onUpdate(double tpf) {
                        entity.setRotation(0); // Stops the spinning
                    }
                })
                .view(new Rectangle(30, 30, Color.BLUE))
                .zIndex(10) // Player is drawn at Z=10
                .build();
    }

    // --- Z-INDEX PILLARS (Hide behind these) ---
    @Spawns("Pillar")
    public Entity newPillar(SpawnData data) {
        return buildPillar(data);
    }

    @Spawns("Pillar ")
    public Entity newPillarAlias(SpawnData data) {
        return buildPillar(data);
    }

    private Entity buildPillar(SpawnData data) {
        PhysicsComponent physics = new PhysicsComponent();
        physics.setBodyType(BodyType.STATIC);
        return entityBuilder(data)
                .type(HeistType.PILLAR)
                .bbox(new HitBox(BoundingShape.box(
                        ((Number) data.get("width")).doubleValue(),
                        ((Number) data.get("height")).doubleValue())))
                .with(new CollidableComponent(true))
                .with(physics)
                .zIndex(20) // Drawn ABOVE the player!
                .build();
    }

    // --- WALLS ---
    @Spawns("Wall")
    public Entity newWall(SpawnData data) {
        return buildWall(data);
    }

    @Spawns("Wall ")
    public Entity newWallAlias(SpawnData data) {
        return buildWall(data);
    }

    @Spawns(" ")
    public Entity newWallSpace(SpawnData data) {
        return buildWall(data);
    }

    @Spawns("")
    public Entity newWallEmpty(SpawnData data) {
        return buildWall(data);
    }

    private Entity buildWall(SpawnData data) {
        PhysicsComponent physics = new PhysicsComponent();
        physics.setBodyType(BodyType.STATIC);
        return entityBuilder(data)
                .type(HeistType.WALL)
                .bbox(new HitBox(BoundingShape.box(
                        ((Number) data.get("width")).doubleValue(),
                        ((Number) data.get("height")).doubleValue())))
                .with(new CollidableComponent(true))
                .with(physics)
                .build();
    }

    // --- BLINKING LASERS ---
    @Spawns("Laser")
    public Entity newLaser(SpawnData data) { return buildLaser(data); }

    @Spawns("Laser ")
    public Entity newLaserAlias(SpawnData data) { return buildLaser(data); }

    private Entity buildLaser(SpawnData data) {
        double w = ((Number) data.get("width")).doubleValue();
        double h = ((Number) data.get("height")).doubleValue();

        // No PhysicsComponent needed! The backend handles the danger zone now.
        return entityBuilder(data)
                .type(HeistType.LASER)
                .with(new BlinkingLaserComponent())
                .view(new javafx.scene.shape.Rectangle(w, h, javafx.scene.paint.Color.rgb(255, 0, 0, 0.3)))
                .build();
    }
    // --- THE Z-INDEX KILLSHOT ---
    @Spawns("Overhead")
    public Entity newOverhead(SpawnData data) {
        return buildOverhead(data);
    }

    @Spawns("Overhead ") // Catches the invisible space typo!
    public Entity newOverheadAlias(SpawnData data) {
        return buildOverhead(data);
    }

    private Entity buildOverhead(SpawnData data) {
        return entityBuilder(data)
                .zIndex(100) // Forces the picture over your head
                .build();
    }

    // --- FRONT DOOR ---
    @Spawns("Exit_Main")
    public Entity newExitMain(SpawnData data) {
        return buildExit(data, HeistType.EXIT_MAIN);
    }

    @Spawns("Exit_Main ")
    public Entity newExitMainAlias(SpawnData data) {
        return buildExit(data, HeistType.EXIT_MAIN);
    }

    // --- TO VAULT ---
    @Spawns("Enter2")
    public Entity newEnter2(SpawnData data) {
        return buildExit(data, HeistType.EXIT_NEXT);
    }

    @Spawns("Enter2 ")
    public Entity newEnter2Alias(SpawnData data) {
        return buildExit(data, HeistType.EXIT_NEXT);
    }

    // --- TO ENTRANCE ---
    @Spawns("Exit2")
    public Entity newExit2(SpawnData data) {
        return buildExit(data, HeistType.EXIT_PREV);
    }

    @Spawns("Exit2 ")
    public Entity newExit2Alias(SpawnData data) {
        return buildExit(data, HeistType.EXIT_PREV);
    }

    private Entity buildExit(SpawnData data, HeistType type) {
        return entityBuilder(data)
                .type(type)
                .bbox(new HitBox(BoundingShape.box(
                        ((Number) data.get("width")).doubleValue(),
                        ((Number) data.get("height")).doubleValue())))
                .with(new CollidableComponent(true))
                .build();
    }

    // --- LOOT ---
    @Spawns("Loot_Spawn")
    public Entity newLoot(SpawnData data) {
        return buildLoot(data);
    }

    @Spawns("Loot_Spawn ")
    public Entity newLootAlias(SpawnData data) {
        return buildLoot(data);
    }

    // --- LOOT ---
    private Entity buildLoot(SpawnData data) {
        return entityBuilder(data)
                .type(HeistType.LOOT)
                .bbox(new HitBox(BoundingShape.box(32, 32)))
                .with(new CollidableComponent(true))
                // REMOVED: .view(new Rectangle(32, 32, Color.GOLD))
                .build();
    }

    // --- GUARDS ---
    @Spawns("Guard_Spawn")
    public Entity newGuard(SpawnData data) {
        return buildGuard(data);
    }

    @Spawns("Guard_Spawn ")
    public Entity newGuardAlias(SpawnData data) {
        return buildGuard(data);
    }

    // --- GUARDS ---
    private Entity buildGuard(SpawnData data) {
        return entityBuilder(data)
                .type(HeistType.GUARD)
                .bbox(new HitBox(BoundingShape.box(32, 32)))
                .with(new CollidableComponent(true))
                // REMOVED: .view(new Rectangle(32, 32, Color.RED))
                .build();
    }
    // --- DUMMY LASER BUTTON (Prevents FXGL crash) ---
    @Spawns("Laser_Button")
    public Entity newLaserButton(SpawnData data) {
        // We just return an empty entity here to satisfy the TMX loader.
        // VaultApp dynamically creates and manages the actual visual laser button based on server state!
        return entityBuilder(data).build();
    }
}