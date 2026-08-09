package com.starsea.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.combat.CombatCommand;
import com.starsea.combat.CombatIntent;
import com.starsea.combat.CombatModule;
import com.starsea.combat.CombatRange;
import com.starsea.combat.CombatResolutionService;
import com.starsea.combat.CombatResult;
import com.starsea.combat.Combatant;
import com.starsea.combat.DamageType;
import com.starsea.combat.ModuleRole;
import com.starsea.contract.ContractStatus;
import com.starsea.contract.TransportContract;
import com.starsea.contract.TransportContractService;
import com.starsea.industry.BlueprintResearchService;
import com.starsea.industry.FacilityType;
import com.starsea.industry.IndustrySeed;
import com.starsea.industry.InMemoryIndustryOutbox;
import com.starsea.industry.ManufacturingJobService;
import com.starsea.industry.MiningCycleService;
import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.market.InMemoryWalletLedger;
import com.starsea.market.MarketMatchingService;
import com.starsea.market.TradeFill;
import com.starsea.ship.DefenseProfile;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 端到端：采矿→精炼→制造→市场→运输→战斗。 */
class IndustryMarketCombatLoopTest {

    @Test
    void mineRefineBuildTradeHaulAndCombatComplete() {
        InMemoryInventoryLedger inventory = new InMemoryInventoryLedger();
        InMemoryWalletLedger wallet = new InMemoryWalletLedger();
        InMemoryIndustryOutbox outbox = new InMemoryIndustryOutbox();
        var catalog = IndustrySeed.catalog();
        var blueprints = new BlueprintResearchService(inventory, catalog);
        var jobs = new ManufacturingJobService(inventory, catalog, blueprints, outbox);
        var mining = new MiningCycleService(inventory, IndustrySeed.belts());
        var market = new MarketMatchingService(inventory, wallet);
        var contracts = new TransportContractService(inventory, wallet);
        var combat = new CombatResolutionService();

        jobs.registerFacility("station-core-01", FacilityType.REFINERY);
        jobs.registerFacility("station-core-01-assembly", FacilityType.ASSEMBLY);

        String seller = "pilot-seller";
        String buyer = "pilot-buyer";
        String prefix = "e2e-" + UUID.randomUUID();

        var mined = mining.cycle(seller, "belt-core-01", "HOLD", 1, prefix + "-mine");
        inventory.transfer(seller, "HOLD", "HANGAR", mined.oreItemId(), mined.quantity());
        inventory.deposit(seller, "HANGAR", "fuel-industrial", IndustrySeed.refineFuelCost(mined.quantity()), null);
        jobs.refine(seller, "station-core-01", mined.oreItemId(), mined.quantity(), prefix + "-refine");
        inventory.deposit(seller, "HANGAR", "mat-electronics-t1", 20, null);
        var bp = blueprints.registerOriginal(seller, "bp-mod-beam-t1");
        var job = jobs.start(seller, bp.instanceId(), "station-core-01-assembly", 1, prefix + "-start");
        jobs.complete(job.jobId());
        jobs.claim(job.jobId(), prefix + "-claim");
        assertTrue(inventory.quantity(seller, "HANGAR", "mod-beam-t1") >= 1);

        market.placeSell(seller, "station-core-01", "mod-beam-t1", 1, 100, prefix + "-sell");
        wallet.deposit(buyer, 10_000);
        List<TradeFill> fills = market.placeBuy(buyer, "station-core-01", "mod-beam-t1", 1, 120, prefix + "-buy");
        assertFalse(fills.isEmpty());
        assertEquals(1, inventory.quantity(buyer, "HANGAR", "mod-beam-t1"));

        wallet.deposit(buyer, 500);
        TransportContract contract = contracts.create(
                buyer, "station-core-01", "station-border-01", "mod-beam-t1",
                1, 100, 40, 10, prefix + "-haul"
        );
        contracts.accept(contract.contractId(), "pilot-carrier", prefix + "-accept");
        TransportContract done = contracts.complete(contract.contractId(), prefix + "-complete");
        assertEquals(ContractStatus.COMPLETED, done.status());

        CombatResult fight = combat.resolve(demoCombat(prefix + "-combat"));
        assertTrue(fight.events().size() >= 1);
        assertTrue(outbox.events().size() >= 1);
    }

    private static CombatCommand demoCombat(String commandId) {
        DefenseProfile profile = new DefenseProfile(120, 100, 80, 0.2, 0.2, 0.2, 0.2);
        Combatant attacker = new Combatant(
                "pilot-local", "hull-frigate-yaohuan-01",
                200, 200, 0, 0, 120, 100, 80, profile, 800, List.of()
        );
        Combatant defender = new Combatant(
                "npc-raider", "hull-frigate-yaohuan-01",
                120, 120, 0, 0, 40, 30, 20, profile, 600, List.of("mod-beam-t1", "ore-common")
        );
        return new CombatCommand(
                commandId, 42L, attacker, defender,
                CombatRange.CLOSE, CombatIntent.SUPPRESS,
                List.of(new CombatModule("mod-beam-t1", ModuleRole.WEAPON, DamageType.THERMAL, 80, 20, true)),
                List.of()
        );
    }
}
