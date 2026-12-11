/*
 * X in Tech: Disintegrator - A mod adding the Disintegrator - a balanced, industrial-style, energy-powered multi-tool, customizable with modular upgrades. Part of the X in Tech series.
 * Copyright (C) 2026 xslrdv
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.xslrdv.xintech.disintegrator;

import com.xslrdv.xintech.disintegrator.network.OpenModificationMenuPayload;
import com.xslrdv.xintech.disintegrator.network.SetEfficiencyPayload;
import com.xslrdv.xintech.disintegrator.network.SetModePayload;
import com.xslrdv.xintech.disintegrator.registry.ModCapabilities;
import com.xslrdv.xintech.disintegrator.registry.ModCreativeTabs;
import com.xslrdv.xintech.disintegrator.registry.ModDataComponents;
import com.xslrdv.xintech.disintegrator.registry.ModItems;
import com.xslrdv.xintech.disintegrator.registry.ModMenus;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(Disintegrator.MODID)
public class Disintegrator {
    public static final String MODID = "xintech_disintegrator";

    public Disintegrator(IEventBus modEventBus) {
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModCapabilities.register(modEventBus);
        ModDataComponents.register(modEventBus);
        modEventBus.addListener(Disintegrator::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
            SetModePayload.TYPE,
            SetModePayload.STREAM_CODEC,
            SetModePayload::handle
        );
        registrar.playToServer(
            SetEfficiencyPayload.TYPE,
            SetEfficiencyPayload.STREAM_CODEC,
            SetEfficiencyPayload::handle
        );
        registrar.playToServer(
            OpenModificationMenuPayload.TYPE,
            OpenModificationMenuPayload.STREAM_CODEC,
            OpenModificationMenuPayload::handle
        );
    }
    
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
