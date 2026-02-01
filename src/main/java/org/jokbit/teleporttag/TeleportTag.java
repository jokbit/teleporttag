package org.jokbit.teleporttag;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jokbit.teleporttag.helper.I18n;
import org.jokbit.teleporttag.item.*;
import org.jokbit.teleporttag.network.BindTagPacket;
import org.slf4j.Logger;

import java.util.Optional;

@Mod(TeleportTag.MODID)
public class TeleportTag
{
    public static final String MODID = "teleporttag";

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> NETHER_TAG = ITEMS.register("nether_tag", () -> new NetherTag(new Item.Properties()));

    public static final RegistryObject<Item> BACKHAUL_TAG = ITEMS.register("backhaul_tag", () -> new BackhaulTag(new Item.Properties()));

    public static final RegistryObject<Item> END_TAG = ITEMS.register("end_tag", () -> new EndTag(new Item.Properties()));

    public static final RegistryObject<Item> BLANK_TAG = ITEMS.register("blank_tag", () -> new BlankTag(new Item.Properties()));

    public static final RegistryObject<Item> BOUND_TAG = ITEMS.register("bound_tag", () -> new BoundTag(new Item.Properties()));

    public static final RegistryObject<Item> THE_DEAD_TAG = ITEMS.register("the_dead_tag", () -> new TheDeadTag(new Item.Properties()));

    public static final RegistryObject<Item> PLAYER_TAG = ITEMS.register("player_tag", () -> new PlayerTag(new Item.Properties()));

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> TELEPORT_TAG_TAB = CREATIVE_MODE_TABS.register("teleport_tag", () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
            .icon(() -> BOUND_TAG.get().getDefaultInstance())
            .title(Component.translatable(I18n.TELEPORTTG))
            .displayItems((parameters, output) -> {
                output.accept(BOUND_TAG.get());
            }).build());

    // 网络通道配置
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public TeleportTag(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();

        modEventBus.addListener(this::commonSetup);

        ITEMS.register(modEventBus);

        registerNetworkPackets();

        CREATIVE_MODE_TABS.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);

        modEventBus.addListener(this::addCreative);

        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void registerNetworkPackets() {
        int packetId = 0;

        // 注册绑定标签数据包
        NETWORK.registerMessage(packetId++,
                BindTagPacket.class,
                BindTagPacket::encode,
                BindTagPacket::new,  // 这个必须是接受 FriendlyByteBuf 的构造函数
                BindTagPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)  // 明确指定方向
        );
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {

    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey() == TELEPORT_TAG_TAB.getKey()){
            event.accept(BACKHAUL_TAG);
            event.accept(NETHER_TAG);
            event.accept(END_TAG);
            event.accept(BLANK_TAG);
            event.accept(BOUND_TAG);
            event.accept(THE_DEAD_TAG);
            event.accept(PLAYER_TAG);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {

    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {

        }
    }
}
