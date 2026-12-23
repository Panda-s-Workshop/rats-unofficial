package com.github.alexthe666.rats.server.misc;

import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;

@SuppressWarnings("unused")
public class PlaneRotationUtil {
	private int yawTimer;
	private float yawVariation;
	private int pitchTimer;
	private float pitchVariation;
	private float prevYawVariation;
	private float prevPitchVariation;

	/**
	 * Resets this ChainBuffer's rotations.
	 */
	public void resetRotations() {
		this.yawVariation = 0.0F;
		this.pitchVariation = 0.0F;
		this.prevYawVariation = 0.0F;
		this.prevPitchVariation = 0.0F;
	}

	private boolean compareDouble(double a, double b) {
		double c = a - b;
		return Math.abs(c - 1.0) <= 3D;
	}

	/**
	 * Calculates the swing amounts for the given entity (Y axis)
	 *
	 * @param maxAngle       the furthest this ChainBuffer can swing
	 * @param bufferTime     the time it takes to swing this buffer in ticks
	 * @param angleDecrement the angle to decrement by for each model piece
	 * @param divisor        the amount to divide the swing amount by
	 * @param entity         the entity with this ChainBuffer
	 */
	public void calculateChainSwingBuffer(float maxAngle, int bufferTime, float angleDecrement, float divisor, LivingEntity entity) {
		this.prevYawVariation = this.yawVariation;
		if (!compareDouble(entity.yBodyRot, entity.yBodyRotO) && Mth.abs(this.yawVariation) < maxAngle) {
			this.yawVariation += Math.clamp((entity.yBodyRotO - entity.yBodyRot) / divisor, -maxAngle, maxAngle);
		}
		if (this.yawVariation > angleDecrement) {
			if (this.yawTimer > bufferTime) {
				this.yawVariation -= angleDecrement;
				if (Mth.abs(this.yawVariation) < angleDecrement) {
					this.yawVariation = angleDecrement;
					this.yawTimer = 0;
				}
			} else {
				this.yawTimer++;
			}
		} else if (this.yawVariation < -angleDecrement) {
			if (this.yawTimer > bufferTime) {
				this.yawVariation += angleDecrement;
				if (Mth.abs(this.yawVariation) < angleDecrement) {
					this.yawVariation = angleDecrement;
					this.yawTimer = 0;
				}
			} else {
				this.yawTimer++;
			}
		}
	}

	public void calculateChainPitchBuffer(float maxAngle, int bufferTime, float angleDecrement, float divisor, LivingEntity entity) {
		this.prevPitchVariation = this.pitchVariation;
		if (!compareDouble(entity.getXRot(), entity.xRotO) && Mth.abs(this.pitchVariation) < maxAngle) {
			this.pitchVariation += Math.clamp((entity.xRotO - entity.getXRot()) / divisor, -maxAngle, maxAngle);
		}
		if (this.pitchVariation > angleDecrement) {
			if (this.pitchTimer > bufferTime) {
				this.pitchVariation -= angleDecrement;
				if (Mth.abs(this.pitchVariation) < angleDecrement) {
					this.pitchVariation = angleDecrement;
					this.pitchTimer = 0;
				}
			} else {
				this.pitchTimer++;
			}
		} else if (this.pitchVariation < -angleDecrement) {
			if (this.pitchTimer > bufferTime) {
				this.pitchVariation += angleDecrement;
				if (Mth.abs(this.pitchVariation) < angleDecrement) {
					this.pitchVariation = angleDecrement;
					this.pitchTimer = 0;
				}
			} else {
				this.pitchTimer++;
			}
		}
	}

	/**
	 * Calculates the wave amounts for the given entity (X axis)
	 *
	 * @param maxAngle       the furthest this ChainBuffer can wave
	 * @param bufferTime     the time it takes to wave this buffer in ticks
	 * @param angleDecrement the angle to decrement by for each model piece
	 * @param divisor        the amount to divide the wave amount by
	 * @param entity         the entity with this ChainBuffer
	 */
	public void calculateChainWaveBuffer(float maxAngle, int bufferTime, float angleDecrement, float divisor, LivingEntity entity) {
		this.prevPitchVariation = this.pitchVariation;
		if (Math.abs(entity.getXRot()) > maxAngle) {
			return;
		}
		if (!compareDouble(entity.getXRot(), entity.xRotO) && Mth.abs(this.pitchVariation) < maxAngle) {
			this.pitchVariation += Math.clamp((entity.xRotO - entity.getXRot()) / divisor, -maxAngle, maxAngle);
		}
		if (this.pitchVariation > angleDecrement) {
			if (this.pitchTimer > bufferTime) {
				this.pitchVariation -= angleDecrement;
				if (Mth.abs(this.pitchVariation) < angleDecrement) {
					this.pitchVariation = 0.0F;
					this.pitchTimer = 0;
				}
			} else {
				this.pitchTimer++;
			}
		} else if (this.pitchVariation < -angleDecrement) {
			if (this.pitchTimer > bufferTime) {
				this.pitchVariation += angleDecrement;
				if (Mth.abs(this.pitchVariation) < angleDecrement) {
					this.pitchVariation = 0.0F;
					this.pitchTimer = 0;
				}
			} else {
				this.pitchTimer++;
			}
		}
	}


	/**
	 * Calculates the flap amounts for the given entity (Z axis)
	 *
	 * @param maxAngle       the furthest this ChainBuffer can wave
	 * @param bufferTime     the time it takes to wave this buffer in ticks
	 * @param angleDecrement the angle to decrement by for each model piece
	 * @param divisor        the amount to divide the wave amount by
	 * @param entity         the entity with this ChainBuffer
	 */
	public void calculateChainFlapBuffer(float maxAngle, int bufferTime, float angleDecrement, float divisor, LivingEntity entity) {
		this.prevYawVariation = this.yawVariation;

		if (!compareDouble(entity.yBodyRot, entity.yBodyRotO) && Mth.abs(this.yawVariation) < maxAngle) {
			this.yawVariation += Math.clamp((entity.yBodyRotO - entity.yBodyRot) / divisor, -maxAngle, maxAngle);
		}
		if (this.yawVariation > angleDecrement) {
			if (this.yawTimer > bufferTime) {
				this.yawVariation -= angleDecrement;
				if (Mth.abs(this.yawVariation) < angleDecrement) {
					this.yawVariation = 0.0F;
					this.yawTimer = 0;
				}
			} else {
				this.yawTimer++;
			}
		} else if (this.yawVariation < -1F * angleDecrement) {
			if (this.yawTimer > bufferTime) {
				this.yawVariation += angleDecrement;
				if (Mth.abs(this.yawVariation) < angleDecrement) {
					this.yawVariation = 0.0F;
					this.yawTimer = 0;
				}
			} else {
				this.yawTimer++;
			}
		}
	}

	/**
	 * Calculates the swing amounts for the given entity (Y axis)
	 *
	 * @param maxAngle       the furthest this ChainBuffer can swing
	 * @param bufferTime     the time it takes to swing this buffer in ticks
	 * @param angleDecrement the angle to decrement by for each model piece
	 * @param entity         the entity with this ChainBuffer
	 */
	public void calculateChainSwingBuffer(float maxAngle, int bufferTime, float angleDecrement, LivingEntity entity) {
		this.calculateChainSwingBuffer(maxAngle, bufferTime, angleDecrement, 1.0F, entity);
	}

	/**
	 * Calculates the wave amounts for the given entity (X axis)
	 *
	 * @param maxAngle       the furthest this ChainBuffer can wave
	 * @param bufferTime     the time it takes to wave this buffer in ticks
	 * @param angleDecrement the angle to decrement by for each model piece
	 * @param entity         the entity with this ChainBuffer
	 */
	public void calculateChainWaveBuffer(float maxAngle, int bufferTime, float angleDecrement, LivingEntity entity) {
		this.calculateChainWaveBuffer(maxAngle, bufferTime, angleDecrement, 1.0F, entity);
	}

	/**
	 * Calculates the flap amounts for the given entity (Z axis)
	 *
	 * @param maxAngle       the furthest this ChainBuffer can wave
	 * @param bufferTime     the time it takes to wave this buffer in ticks
	 * @param angleDecrement the angle to decrement by for each model piece
	 * @param entity         the entity with this ChainBuffer
	 */
	public void calculateChainFlapBuffer(float maxAngle, int bufferTime, float angleDecrement, LivingEntity entity) {
		this.calculateChainFlapBuffer(maxAngle, bufferTime, angleDecrement, 1.0F, entity);
	}

	// The (float partialTick, ...) overloads below are dist-safe; the no-arg convenience overloads
	// query Minecraft for the partial tick and are therefore @OnlyIn(Dist.CLIENT).

	/**
	 * Applies this buffer on the Y axis to the given array of model boxes.
	 *
	 * @param boxes the box array
	 */
	public void applyChainSwingBuffer(float partialTick, BasicModelPart... boxes) {
		float rotateAmount = 0.01745329251F * Mth.lerp(this.prevYawVariation, this.yawVariation, partialTick) / boxes.length;
		for (BasicModelPart box : boxes) {
			box.rotateAngleY += rotateAmount;
		}
	}

	public void applyChainSwingBuffer(BasicModelPart... boxes) {
		this.applyChainSwingBuffer(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), boxes);
	}

	/**
	 * Applies this buffer on the X axis to the given array of model boxes.
	 *
	 * @param boxes the box array
	 */
	public void applyChainWaveBuffer(float partialTick, BasicModelPart... boxes) {
		float rotateAmount = 0.01745329251F * Mth.lerp(this.prevPitchVariation, this.pitchVariation, partialTick) / boxes.length;
		for (BasicModelPart box : boxes) {
			box.rotateAngleX += rotateAmount;
		}
	}

	public void applyChainWaveBuffer(BasicModelPart... boxes) {
		this.applyChainWaveBuffer(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), boxes);
	}

	/**
	 * Applies this buffer on the Z axis to the given array of model boxes.
	 *
	 * @param boxes the box array
	 */
	public void applyChainFlapBuffer(float partialTick, BasicModelPart... boxes) {
		float rotateAmount = 0.01745329251F * Mth.lerp(partialTick, this.prevYawVariation, this.yawVariation) / boxes.length;
		for (BasicModelPart box : boxes) {
			box.rotateAngleZ += rotateAmount;
		}
	}

	public void applyChainFlapBuffer(BasicModelPart... boxes) {
		this.applyChainFlapBuffer(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), boxes);
	}

	/**
	 * Applies this buffer on the Z axis to the given array of model boxes. Reverses the calculation.
	 *
	 * @param boxes the box array
	 */
	public void applyChainFlapBufferReverse(float partialTick, BasicModelPart... boxes) {
		float rotateAmount = 0.01745329251F * Mth.lerp(partialTick, this.prevYawVariation, this.yawVariation) / boxes.length;
		for (BasicModelPart box : boxes) {
			box.rotateAngleZ -= rotateAmount * 0.5F;
		}
	}

	public void applyChainFlapBufferReverse(BasicModelPart... boxes) {
		this.applyChainFlapBufferReverse(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), boxes);
	}

	public void applyChainSwingBufferReverse(float partialTick, BasicModelPart... boxes) {
		float rotateAmount = 0.01745329251F * Mth.lerp(partialTick, this.prevYawVariation, this.yawVariation) / boxes.length;
		for (BasicModelPart box : boxes) {
			box.rotateAngleY -= rotateAmount;
		}
	}

	public void applyChainSwingBufferReverse(BasicModelPart... boxes) {
		this.applyChainSwingBufferReverse(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), boxes);
	}

	public void applyChainWaveBufferReverse(float partialTick, BasicModelPart... boxes) {
		float rotateAmount = 0.01745329251F * Mth.lerp(partialTick, this.prevPitchVariation, this.pitchVariation) / boxes.length;
		for (BasicModelPart box : boxes) {
			box.rotateAngleX -= rotateAmount;
		}
	}

	public void applyChainWaveBufferReverse(BasicModelPart... boxes) {
		this.applyChainWaveBufferReverse(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), boxes);
	}

}