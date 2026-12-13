/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.easymodelentities.network.shoulder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EasyModelShoulderNetworkTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @AfterEach
  void resetSender() {
    EasyModelShoulderNetwork.setSender(EasyModelShoulderNetwork.Sender.NONE);
  }

  private static ServerLevel level(ResourceKey<Level> dimension) {
    ServerLevel level = mock(ServerLevel.class);
    when(level.dimension()).thenReturn(dimension);
    return level;
  }

  @Test
  void resendsUnchangedShoulderDataAfterADimensionChange() {
    ServerLevel overworld = level(Level.OVERWORLD);
    ServerLevel nether = level(Level.NETHER);
    ServerPlayer player = mock(ServerPlayer.class);
    CompoundTag shoulderEntity = new CompoundTag();
    shoulderEntity.putString("id", "easy_model_entities:ground");
    when(player.getId()).thenReturn(42);
    when(player.getShoulderEntityLeft()).thenReturn(shoulderEntity);
    when(player.getShoulderEntityRight()).thenReturn(new CompoundTag());
    when(player.level()).thenReturn(overworld);
    MinecraftServer server = mock(MinecraftServer.class);
    PlayerList playerList = mock(PlayerList.class);
    when(server.getPlayerList()).thenReturn(playerList);
    when(playerList.getPlayers()).thenReturn(List.of(player));
    List<ClientboundEasyModelShoulderPacket> sentPackets = new ArrayList<>();
    EasyModelShoulderNetwork.setSender(
        new EasyModelShoulderNetwork.Sender() {
          @Override
          public void sendToTrackingAndSelf(
              Entity entity, ClientboundEasyModelShoulderPacket packet) {
            sentPackets.add(packet);
          }
        });

    EasyModelShoulderNetwork.tick(server);
    EasyModelShoulderNetwork.tick(server);
    when(player.level()).thenReturn(nether);
    EasyModelShoulderNetwork.tick(server);

    assertEquals(2, sentPackets.size());
  }
}
