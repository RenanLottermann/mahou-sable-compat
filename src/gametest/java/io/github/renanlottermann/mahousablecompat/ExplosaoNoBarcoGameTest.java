package io.github.renanlottermann.mahousablecompat;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import stepsword.mahoutsukai.config.MTConfig;
import stepsword.mahoutsukai.entity.mahoujin.BeamProjectileEntity;
import stepsword.mahoutsukai.item.ModItems;
import stepsword.mahoutsukai.item.spells.mystic.MysticStaff.MysticStaff;

/**
 * Cada teste monta um barco do Sable, mira nele e solta a magia. Sem os mixins do mod, os testes de explosão
 * não falham: travam o servidor, como acontecia no jogo.
 */
@GameTestHolder(MahouSableCompat.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExplosaoNoBarcoGameTest {
    private static final BlockPos CENTRO_DO_BARCO = new BlockPos(12, 12, 12);
    /** Bloco comum do mundo, ao lado do barco. Se ele sumir, a explosão aconteceu no lugar certo. */
    private static final BlockPos BLOCO_VIZINHO = CENTRO_DO_BARCO.offset(3, 0, 0);
    /** A partir daqui, somar 1 a um float pode não mudar o valor. */
    private static final double LIMITE_DO_FLOAT = 16_777_216;
    /** O barco só pode ser atingido depois de alguns ticks de física. */
    private static final int TICKS_ATE_O_BARCO_EXISTIR = 3;

    @GameTest(template = "vazio", batch = "mira")
    public static void miraDevolveAPosicaoRealDoBarco(GameTestHelper helper) {
        mirarNumBarco(helper, (jogador, centroDoBarco) -> {
            Vec3 alvo = ModItems.explosionStaff.get().getTargetBlock(jogador);
            helper.assertTrue(alvo.distanceTo(centroDoBarco) < 4, "alvo longe do barco: " + alvo);
            helper.succeed();
        });
    }

    @GameTest(template = "vazio", batch = "mira_fora_do_barco")
    public static void miraForaDeUmBarcoNaoMuda(GameTestHelper helper) {
        helper.setBlock(CENTRO_DO_BARCO, Blocks.STONE);
        BlockPos bloco = helper.absolutePos(CENTRO_DO_BARCO);
        Vec3 alvo = ModItems.explosionStaff.get().getTargetBlock(jogadorMirandoEm(helper, bloco.getCenter()));
        helper.assertTrue(BlockPos.containing(alvo).equals(bloco), "alvo errado: " + alvo + ", esperado " + bloco);
        helper.succeed();
    }

    @GameTest(template = "vazio", batch = "explosao_grande")
    public static void explosaoGrandeAconteceNoBarco(GameTestHelper helper) {
        mirarNumBarco(helper, (jogador, centroDoBarco) -> {
            MTConfig.MYSTIC_STAFF_WORLD_DAMAGE = true;
            MTConfig.MYSTIC_STAFF_BIG_SIZE = 6;

            MysticStaff cajado = ModItems.explosionStaff.get();
            ItemStack item = new ItemStack(cajado);
            cajado.onUseTick(helper.getLevel(), jogador, item, cajado.getUseDuration(item, jogador));
            MysticStaff.staffs.get(jogador.getUUID()).growthStopped = true; // magia carregada até o fim
            cajado.releaseUsing(item, helper.getLevel(), jogador, 0);

            helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.AIR, BLOCO_VIZINHO));
        });
    }

    @GameTest(template = "vazio", batch = "explosao_em_area")
    public static void explosaoEmAreaAconteceNoBarco(GameTestHelper helper) {
        mirarNumBarco(helper, (jogador, centroDoBarco) -> {
            MTConfig.MYSTIC_STAFF_WORLD_DAMAGE = true;
            MTConfig.MYSTIC_STAFF_AOE_SIZE = 6;

            BeamProjectileEntity raio = new BeamProjectileEntity(helper.getLevel());
            raio.setPos(jogador.getEyePosition());
            raio.setCasterUUID(jogador.getUUID());
            raio.onHit(mira(jogador));

            helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.AIR, BLOCO_VIZINHO));
        });
    }

    /** Monta um barco e roda o teste com um jogador mirando nele. O teste recebe o jogador e o centro real do barco. */
    private static void mirarNumBarco(GameTestHelper helper, BiConsumer<ServerPlayer, Vec3> teste) {
        BlockPos centro = helper.absolutePos(CENTRO_DO_BARCO);
        List<BlockPos> blocos = BlockPos.betweenClosedStream(centro.offset(-1, -1, -1), centro.offset(1, 1, 1))
                .map(BlockPos::immutable)
                .toList();
        blocos.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState()));
        ServerSubLevel barco =
                SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), centro, blocos, BoundingBox3i.from(blocos));
        helper.setBlock(BLOCO_VIZINHO, Blocks.DIRT);

        helper.runAfterDelay(TICKS_ATE_O_BARCO_EXISTIR, () -> {
            Vec3 centroDoBarco = JOMLConversion.toMojang(barco.logicalPose().position());
            ServerPlayer jogador = jogadorMirandoEm(helper, centroDoBarco);
            HitResult mira = mira(jogador);
            helper.assertTrue(
                    mira.getType() == HitResult.Type.BLOCK
                            && Math.abs(((BlockHitResult) mira).getBlockPos().getX()) > LIMITE_DO_FLOAT,
                    "o teste não acertou o barco em " + centroDoBarco + ": " + mira.getType() + " em " + mira.getLocation());
            teste.accept(jogador, centroDoBarco);
        });
    }

    /** O jogador simulado do Minecraft não aceita os pacotes de rede do Sable. O FakePlayer os ignora. */
    private static ServerPlayer jogadorMirandoEm(GameTestHelper helper, Vec3 alvo) {
        ServerPlayer jogador = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "teste"));
        jogador.gameMode.changeGameModeForPlayer(GameType.CREATIVE); // magias sem custo de mana
        jogador.moveTo(alvo.x, alvo.y - jogador.getEyeHeight(), alvo.z - 8, 0, 0);
        jogador.setYHeadRot(0);
        helper.getLevel().addNewPlayer(jogador);
        return jogador;
    }

    private static HitResult mira(ServerPlayer jogador) {
        return jogador.pick(20, 1, false);
    }
}
