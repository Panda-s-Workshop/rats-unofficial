package com.github.alexthe666.rats.server.block.entity;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.registry.RatlantisItemRegistry;
import com.github.alexthe666.rats.registry.RatsBlockEntityRegistry;
import com.github.alexthe666.rats.registry.RatsItemRegistry;
import com.github.alexthe666.rats.registry.RatsParticleRegistry;
import com.github.alexthe666.rats.server.inventory.UpgradeCombinerMenu;
import com.github.alexthe666.rats.server.items.upgrades.BaseRatUpgradeItem;
import com.github.alexthe666.rats.server.items.upgrades.CombinedRatUpgradeItem;
import com.github.alexthe666.rats.server.misc.RatsLangConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.HolderLookup;

public class UpgradeCombinerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, MenuProvider {

	private static final int[] SLOTS_TOP = new int[]{0, 2};
	private static final int[] SLOTS_SIDE = new int[]{1};
	private static final int[] SLOTS_BOTTOM = new int[]{3};
	public int tickCount;
	public float ratRotation;
	public float ratRotationPrev;
	public float tRot;
	public int burnTime;
	public int burnDuration;
	public int cookTime;
	public int totalCookTime;
	// 26.3: SidedInvWrapper is gone; WorldlyContainerWrapper is the transfer-API equivalent. Created lazily because the
	// wrapper reads the container size, and combinerStacks is not set yet while the fields initialise.
	@Nullable
	private ResourceHandler<ItemResource> topHandler, bottomHandler, sideHandler;

	@Nullable
	public ResourceHandler<ItemResource> itemHandler(@Nullable Direction side) {
		if (this.remove || side == null) return null;
		if (side == Direction.UP) {
			if (this.topHandler == null) this.topHandler = new WorldlyContainerWrapper(this, Direction.UP);
			return this.topHandler;
		}
		if (side == Direction.DOWN) {
			if (this.bottomHandler == null) this.bottomHandler = new WorldlyContainerWrapper(this, Direction.DOWN);
			return this.bottomHandler;
		}
		if (this.sideHandler == null) this.sideHandler = new WorldlyContainerWrapper(this, Direction.NORTH);
		return this.sideHandler;
	}
	private NonNullList<ItemStack> combinerStacks = NonNullList.withSize(4, ItemStack.EMPTY);
	public final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case 0 -> UpgradeCombinerBlockEntity.this.cookTime;
				case 1 -> UpgradeCombinerBlockEntity.this.totalCookTime;
				case 2 -> UpgradeCombinerBlockEntity.this.burnTime;
				case 3 -> UpgradeCombinerBlockEntity.this.burnDuration;
				default -> 0;
			};
		}

		@Override
		public void set(int index, int value) {
			switch (index) {
				case 0 -> UpgradeCombinerBlockEntity.this.cookTime = value;
				case 1 -> UpgradeCombinerBlockEntity.this.totalCookTime = value;
				case 2 -> UpgradeCombinerBlockEntity.this.burnTime = value;
				case 3 -> UpgradeCombinerBlockEntity.this.burnDuration = value;
			}

		}

		@Override
		public int getCount() {
			return 4;
		}
	};

	public UpgradeCombinerBlockEntity(BlockPos pos, BlockState state) {
		super(RatsBlockEntityRegistry.UPGRADE_COMBINER.get(), pos, state);
	}

	public static int getItemBurnTime(ItemStack stack) {
		return stack.getItem() == getFuel() ? 150 : 0;
	}

	public static Item getFuel() {
		if (RatsMod.RATLANTIS_DATAPACK_ENABLED) {
			return RatlantisItemRegistry.GEM_OF_RATLANTIS.get();
		} else {
			return Items.EMERALD;
		}
	}

	// 1.21: getRenderBoundingBox() lives on IBlockEntityExtension (NeoForge interface mixed onto
	// BlockEntity at runtime). It isn't a Java-level override on BaseContainerBlockEntity, so no
	// @Override here — NeoForge's interface dispatch picks this up. Expanding the box keeps the
	// floating upgrade items above the combiner from frustum-culling at sharp camera angles.
	public AABB getRenderBoundingBox() {
		return new AABB(net.minecraft.world.phys.Vec3.atLowerCornerOf(this.getBlockPos()), net.minecraft.world.phys.Vec3.atLowerCornerOf(this.getBlockPos().offset(1, 2, 1)));
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.combinerStacks;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.combinerStacks = items;
	}

	@Override
	public int getContainerSize() {
		return this.combinerStacks.size();
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack itemstack : this.combinerStacks) {
			if (!itemstack.isEmpty()) {
				return false;
			}
		}

		return true;
	}

	@Override
	public ItemStack getItem(int index) {
		return this.combinerStacks.get(index);
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		return ContainerHelper.removeItem(this.combinerStacks, index, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		return ContainerHelper.takeItem(this.combinerStacks, index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		ItemStack itemstack = this.combinerStacks.get(index);
		boolean flag = !stack.isEmpty() && stack.is(itemstack.getItem()) && ItemStack.isSameItemSameComponents(stack, itemstack);
		this.combinerStacks.set(index, stack);

		if (stack.getCount() > this.getMaxStackSize()) {
			stack.setCount(this.getMaxStackSize());
		}

		if (index == 0 && !flag) {
			this.totalCookTime = 300;
			this.cookTime = 0;
			this.setChanged();
		}
	}

	@Override
	protected void loadAdditional(ValueInput compound) {
		super.loadAdditional(compound);
		this.combinerStacks = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(compound, this.combinerStacks);
		this.burnTime = compound.getIntOr("BurnTime", 0);
		this.cookTime = compound.getIntOr("CookTime", 0);
		this.totalCookTime = compound.getIntOr("CookTimeTotal", 0);
		this.burnDuration = getItemBurnTime(this.combinerStacks.get(1));
	}

	@Override
	public void saveAdditional(ValueOutput compound) {
		super.saveAdditional(compound);
		compound.putInt("BurnTime", (short) this.burnTime);
		compound.putInt("CookTime", (short) this.cookTime);
		compound.putInt("CookTimeTotal", (short) this.totalCookTime);
		ContainerHelper.saveAllItems(compound, this.combinerStacks);
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	public boolean isBurning() {
		return this.burnTime > 0;
	}

	public static void tick(Level level, BlockPos pos, BlockState state, UpgradeCombinerBlockEntity te) {
		te.totalCookTime = 300;
		te.ratRotationPrev = te.ratRotation;
		te.tickCount++;
		Player player = level.getNearestPlayer((float) pos.getX() + 0.5F, (float) pos.getY() + 0.5F, (float) pos.getZ() + 0.5F, 10.0D, false);
		if (player != null) {
			double d0 = player.getX() - (double) ((float) pos.getX() + 0.5F);
			double d1 = player.getZ() - (double) ((float) pos.getZ() + 0.5F);
			te.tRot = (float) Mth.atan2(d1, d0);
		} else {
			te.tRot += 0.04F;
		}

		while (te.ratRotation >= (float) Math.PI) {
			te.ratRotation -= ((float) Math.PI * 2F);
		}

		while (te.ratRotation < -(float) Math.PI) {
			te.ratRotation += ((float) Math.PI * 2F);
		}
		float f2;

		for (f2 = te.tRot - te.ratRotation; f2 >= (float) Math.PI; f2 -= ((float) Math.PI * 2F)) {
		}

		while (f2 < -(float) Math.PI) {
			f2 += ((float) Math.PI * 2F);
		}

		te.ratRotation += f2 * 0.4F;


		if (te.isBurning()) {
			--te.burnTime;
		}

		if (level.isClientSide()) {
			float radius = (float) Math.sin(te.tickCount * 0.1D);
			double extraY = pos.getY() + 1.05;
			for (int i = 0; i < 3; i++) {
				float angle = (0.01745329251F * (te.tickCount * 4 + i * 120));
				double extraX = (double) (radius * Mth.sin((float) (Math.PI + angle))) + pos.getX() + 0.5D;
				double extraZ = (double) (radius * Mth.cos(angle)) + pos.getZ() + 0.5D;
				level.addParticle(RatsParticleRegistry.UPGRADE_COMBINER.get(), extraX, extraY, extraZ, 0F, 0F, 0F);
			}
		}

		ItemStack fuel = te.combinerStacks.get(1);
		if (te.isBurning() || !fuel.isEmpty() && !te.combinerStacks.get(0).isEmpty() && !te.combinerStacks.get(2).isEmpty()) {
			if (!te.isBurning() && te.canSmelt()) {
				te.burnTime = getItemBurnTime(fuel);
				te.burnDuration = te.burnTime;

				if (te.isBurning()) {

					if (!fuel.isEmpty()) {
						Item item = fuel.getItem();
						fuel.shrink(1);

						if (fuel.isEmpty()) {
							// 26.1: crafting remainders are ItemStackTemplates now.
							net.minecraft.world.item.ItemStackTemplate remainder = item.getCraftingRemainder();
							te.combinerStacks.set(1, remainder != null ? remainder.create() : ItemStack.EMPTY);
						}
					}
				}
			}

			if (te.isBurning() && te.canSmelt()) {
				++te.cookTime;

				if (te.cookTime == te.totalCookTime) {
					te.cookTime = 0;
					te.totalCookTime = 300;
					te.smeltItem();
				}
			} else {
				te.cookTime = 0;
			}
		} else if (!te.isBurning() && te.cookTime > 0) {
			te.cookTime = Math.clamp(te.cookTime - 2, 0, te.totalCookTime);
		}
	}

	public void smeltItem() {
		if (this.canSmelt()) {
			ItemStack itemstack = this.combinerStacks.get(0);
			ItemStack itemstack2 = this.combinerStacks.get(3);
			ItemStack itemstack1 = this.getCombinerResult(itemstack, this.combinerStacks.get(2));

			if (itemstack2.isEmpty()) {
				this.combinerStacks.set(3, itemstack1.copy());
			} else if (itemstack2.is(itemstack1.getItem())) {
				itemstack2.grow(itemstack1.getCount());
			}
			itemstack.shrink(1);
			this.combinerStacks.get(2).shrink(1);
		}
	}

	private ItemStack getCombinerResult(ItemStack combiner, ItemStack stack) {
		CompoundTag tag = combiner.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
		NonNullList<ItemStack> nonnulllist = NonNullList.withSize(27, ItemStack.EMPTY);
		net.minecraft.core.HolderLookup.Provider provider = this.getLevel() != null ? this.getLevel().registryAccess() : null;
		if (tag.contains("Items") && provider != null) {
			// 26.1: ContainerHelper reads from a ValueInput, so bridge the item's CompoundTag.
			ContainerHelper.loadAllItems(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, provider, tag), nonnulllist);
		}
		int addIndex = -1;
		for (int i = 0; i < nonnulllist.size(); i++) {
			if (nonnulllist.get(i) == ItemStack.EMPTY) {
				addIndex = i;
				break;
			}
		}
		if (addIndex == -1) {
			return combiner.copy();
		}
		nonnulllist.set(addIndex, stack.copy());
		if (provider != null) {
			// 26.1: ContainerHelper writes to a ValueOutput, so bridge back into the CompoundTag.
			net.minecraft.world.level.storage.TagValueOutput output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, provider);
			ContainerHelper.saveAllItems(output, nonnulllist, true);
			tag.put("Items", output.buildResult().get("Items"));
		}
		combiner.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		return combiner.copy();
	}

	public boolean canSmelt() {
		if (!this.combinerStacks.get(0).isEmpty() && this.combinerStacks.get(0).is(RatsItemRegistry.RAT_UPGRADE_COMBINED.get())) {
			return CombinedRatUpgradeItem.canCombineWithUpgrade(this.combinerStacks.get(0), this.combinerStacks.get(2));
		}
		return false;
	}

	public static boolean canCombine(ItemStack combinerSlot, ItemStack toBeCombinedSlot) {
		if (!combinerSlot.isEmpty() && combinerSlot.is(RatsItemRegistry.RAT_UPGRADE_COMBINED.get())) {
			return CombinedRatUpgradeItem.canCombineWithUpgrade(combinerSlot, toBeCombinedSlot);
		}
		return false;
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		if (index == 3) {
			return false;
		} else if (index == 2) {
			return stack.getItem() instanceof BaseRatUpgradeItem && !(stack.getItem() instanceof CombinedRatUpgradeItem);
		} else if (index == 1) {
			return stack.getItem() == getFuel();
		} else {
			return stack.getItem() instanceof CombinedRatUpgradeItem;
		}
	}

	@Override
	public void clearContent() {
		this.combinerStacks.clear();
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		if (side == Direction.DOWN) {
			return SLOTS_BOTTOM;
		} else if (side == Direction.UP) {
			return SLOTS_TOP;
		} else {
			return SLOTS_SIDE;
		}
	}

	@Override
	public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
		return this.canPlaceItem(index, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
		return direction == Direction.DOWN && index == 1;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable(RatsLangConstants.UPGRADE_COMBINER);
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory player) {
		return new UpgradeCombinerMenu(id, this, player, this.data);
	}
}
