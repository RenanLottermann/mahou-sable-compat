package io.github.renanlottermann.mahousablecompat;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3d;
import stepsword.mahoutsukai.config.MTConfig;
import stepsword.mahoutsukai.entity.mahoujin.BeamProjectileEntity;
import stepsword.mahoutsukai.item.ModItems;
import stepsword.mahoutsukai.item.spells.mystic.MysticStaff.Bakuretsu;
import stepsword.mahoutsukai.item.spells.mystic.MysticStaff.MysticStaff;

/**
 * Cada teste monta um barco do Sable e solta uma explosão nele. Sem os mixins de mira do mod, os testes que usam
 * as magias não falham: travam o servidor, como acontecia no jogo.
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

    /** Quantos blocos o barco tem para cada lado do centro. */
    private static final Vec3i PEQUENO = new Vec3i(1, 1, 1);
    private static final Vec3i COMPRIDO = new Vec3i(7, 1, 1);

    // Mira

    @GameTest(template = "vazio", batch = "mira")
    public static void miraDevolveAPosicaoRealDoBarco(GameTestHelper helper) {
        comBarco(helper, PEQUENO, Blocks.OAK_PLANKS, barco -> {
            Vec3 alvo = ModItems.explosionStaff.get().getTargetBlock(jogadorMirandoNoBarco(helper, barco));
            helper.assertTrue(alvo.distanceTo(centro(barco)) < 4, "alvo longe do barco: " + alvo);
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

    // As duas magias, do jeito que o jogador as usa

    @GameTest(template = "vazio", batch = "explosao_grande")
    public static void explosaoGrandeDestroiOBarco(GameTestHelper helper) {
        comBarco(helper, PEQUENO, Blocks.OAK_PLANKS, barco -> {
            // O centro desta explosão fica acima do alvo, a metade do raio mais 2 blocos
            MTConfig.MYSTIC_STAFF_BIG_SIZE = 12;

            ServerPlayer jogador = jogadorMirandoNoBarco(helper, barco);
            MysticStaff cajado = ModItems.explosionStaff.get();
            ItemStack item = new ItemStack(cajado);
            cajado.onUseTick(helper.getLevel(), jogador, item, cajado.getUseDuration(item, jogador));
            MysticStaff.staffs.get(jogador.getUUID()).growthStopped = true; // magia carregada até o fim
            cajado.releaseUsing(item, helper.getLevel(), jogador, 0);

            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.AIR, BLOCO_VIZINHO);
                conferirBlocos(helper, barco, 0);
            });
        });
    }

    @GameTest(template = "vazio", batch = "explosao_em_area")
    public static void explosaoEmAreaDestroiOBarco(GameTestHelper helper) {
        comBarco(helper, PEQUENO, Blocks.OAK_PLANKS, barco -> {
            MTConfig.MYSTIC_STAFF_AOE_SIZE = 6;

            ServerPlayer jogador = jogadorMirandoNoBarco(helper, barco);
            BeamProjectileEntity raio = new BeamProjectileEntity(helper.getLevel());
            raio.setPos(jogador.getEyePosition());
            raio.setCasterUUID(jogador.getUUID());
            raio.onHit(mira(jogador));

            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.AIR, BLOCO_VIZINHO);
                conferirBlocos(helper, barco, 0);
            });
        });
    }

    // O que acontece com o barco

    @GameTest(template = "vazio", batch = "barco_comprido")
    public static void barcoCompridoPerdeSoAPontaEEhEmpurrado(GameTestHelper helper) {
        comBarco(helper, COMPRIDO, Blocks.OAK_PLANKS, barco -> {
            int antes = contarBlocos(barco);
            BlockPos outraPonta = blocoDoBarco(barco, centro(barco).add(7, 0, 0));
            explodir(helper, centro(barco).add(-7, 0, 0), 4);

            int depois = contarBlocos(barco);
            helper.assertTrue(depois > antes / 2 && depois < antes, "blocos: " + antes + " -> " + depois);
            helper.assertTrue(!helper.getLevel().getBlockState(outraPonta).isAir(), "a ponta longe da explosão sumiu");
            double velocidade = velocidade(barco).x;
            helper.assertTrue(velocidade > 0.1 && velocidade < 20, "empurrão errado: " + velocidade);
            helper.succeed();
        });
    }

    @GameTest(template = "vazio", batch = "barco_girado")
    public static void barcoGiradoPerdeAPontaCerta(GameTestHelper helper) {
        comBarco(helper, COMPRIDO, Blocks.OAK_PLANKS, barco -> {
            barco.logicalPose().orientation().rotationY(Math.PI / 2); // o comprimento passa do eixo X para o Z
            barco.updateBoundingBox();
            BlockPos atingida = blocoDoBarco(barco, centro(barco).add(0, 0, -7));
            BlockPos outraPonta = blocoDoBarco(barco, centro(barco).add(0, 0, 7));
            helper.assertTrue(Math.abs(atingida.getX() - outraPonta.getX()) == 14, "o barco não girou");

            explodir(helper, centro(barco).add(0, 0, -7), 4);

            helper.assertTrue(helper.getLevel().getBlockState(atingida).isAir(), "a ponta atingida não quebrou");
            helper.assertTrue(!helper.getLevel().getBlockState(outraPonta).isAir(), "a ponta longe da explosão sumiu");
            helper.succeed();
        });
    }

    @GameTest(template = "vazio", batch = "obsidiana")
    public static void barcoDeObsidianaResiste(GameTestHelper helper) {
        explosaoNaoMudaOBarco(helper, Blocks.OBSIDIAN, () -> {}, () -> {});
    }

    @GameTest(template = "vazio", batch = "sem_dano_ao_mundo")
    public static void semDanoAoMundoOBarcoFicaInteiro(GameTestHelper helper) {
        explosaoNaoMudaOBarco(
                helper, Blocks.OAK_PLANKS, () -> MTConfig.MYSTIC_STAFF_WORLD_DAMAGE = false, () -> {});
    }

    @GameTest(template = "vazio", batch = "protecao")
    public static void outroModPodeProtegerOBarco(GameTestHelper helper) {
        Consumer<ExplosionEvent.Detonate> protecao = evento -> evento.getAffectedBlocks().clear();
        // O teste roda sozinho no lote dele, então a proteção não afeta os outros
        explosaoNaoMudaOBarco(
                helper,
                Blocks.OAK_PLANKS,
                () -> NeoForge.EVENT_BUS.addListener(ExplosionEvent.Detonate.class, protecao),
                () -> NeoForge.EVENT_BUS.unregister(protecao));
    }

    private static void explosaoNaoMudaOBarco(
            GameTestHelper helper, Block bloco, Runnable antesDaExplosao, Runnable depoisDaExplosao) {
        comBarco(helper, PEQUENO, bloco, barco -> {
            antesDaExplosao.run();
            int antes = contarBlocos(barco);
            try {
                explodir(helper, centro(barco).add(-2, 0, 0), 6);
            } finally {
                depoisDaExplosao.run();
            }
            conferirBlocos(helper, barco, antes);
            helper.assertTrue(Math.abs(velocidade(barco).x) < 0.1, "o barco foi empurrado: " + velocidade(barco));
            helper.succeed();
        });
    }

    // Apoio

    /** Monta um barco e roda o teste quando ele já pode ser atingido. */
    private static void comBarco(GameTestHelper helper, Vec3i tamanho, Block bloco, Consumer<ServerSubLevel> teste) {
        MTConfig.MYSTIC_STAFF_WORLD_DAMAGE = true;
        BlockPos centro = helper.absolutePos(CENTRO_DO_BARCO);
        List<BlockPos> blocos = BlockPos.betweenClosedStream(centro.subtract(tamanho), centro.offset(tamanho))
                .map(BlockPos::immutable)
                .toList();
        blocos.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, bloco.defaultBlockState()));
        ServerSubLevel barco =
                SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), centro, blocos, BoundingBox3i.from(blocos));
        if (tamanho.equals(PEQUENO)) {
            helper.setBlock(BLOCO_VIZINHO, Blocks.DIRT);
        }
        helper.runAfterDelay(TICKS_ATE_O_BARCO_EXISTIR, () -> {
            conferirBlocos(helper, barco, blocos.size());
            teste.accept(barco);
        });
    }

    private static void explodir(GameTestHelper helper, Vec3 centro, int raio) {
        new Bakuretsu(raio, (float) centro.x, (float) centro.y, (float) centro.z, 1)
                .explosionA(helper.getLevel(), jogadorMirandoEm(helper, centro));
    }

    /** Centro de massa do barco, no mundo. */
    private static Vec3 centro(ServerSubLevel barco) {
        return JOMLConversion.toMojang(barco.logicalPose().position());
    }

    /** Coordenada interna do bloco do barco que está nesta posição do mundo. */
    private static BlockPos blocoDoBarco(ServerSubLevel barco, Vec3 noMundo) {
        return BlockPos.containing(barco.logicalPose().transformPositionInverse(noMundo));
    }

    private static Vector3d velocidade(ServerSubLevel barco) {
        return SubLevelPhysicsSystem.get(barco.getLevel()).getPhysicsHandle(barco).getLinearVelocity(new Vector3d());
    }

    private static int contarBlocos(ServerSubLevel barco) {
        return barco.isRemoved()
                ? 0
                : (int) BlockPos.betweenClosedStream(barco.getPlot().getBoundingBox().toMojang())
                        .filter(pos -> !barco.getLevel().getBlockState(pos).isAir())
                        .count();
    }

    private static void conferirBlocos(GameTestHelper helper, ServerSubLevel barco, int esperado) {
        int blocos = contarBlocos(barco);
        helper.assertTrue(blocos == esperado, "o barco tem " + blocos + " blocos, esperado " + esperado);
    }

    private static ServerPlayer jogadorMirandoNoBarco(GameTestHelper helper, ServerSubLevel barco) {
        ServerPlayer jogador = jogadorMirandoEm(helper, centro(barco));
        HitResult mira = mira(jogador);
        helper.assertTrue(
                mira.getType() == HitResult.Type.BLOCK
                        && Math.abs(((BlockHitResult) mira).getBlockPos().getX()) > LIMITE_DO_FLOAT,
                "o teste não acertou o barco em " + centro(barco) + ": " + mira.getType() + " em " + mira.getLocation());
        return jogador;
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
