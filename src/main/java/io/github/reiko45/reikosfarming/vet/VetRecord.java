package io.github.reiko45.reikosfarming.vet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.care.CareState;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

/**
 * A farm animal's vet record: its wound and lame leg, if it has them, and whether they've been treated; until when it's
 * vaccinated and dewormed; and how far it's along to healing its next bit of health. Kept as the
 * {@code reikosfarming:vet_record} data attachment on the animal and saved with it (when there's anything on it).
 *
 * <p>The client hears whether the animal is wounded or lame and whether that's been treated, whether it has ticks or worms
 * (which the server keeps elsewhere: {@link Injuries#checkOn} copies them here), and until when it's vaccinated and dewormed,
 * so the Vet Bench's board and the Stethoscope can show it all. The server sends it again only when one of those changes.
 */
public final class VetRecord {
    /** "Never", for the times below. */
    public static final long NEVER = CareState.NEVER;

    /** When the animal was wounded, or {@link #NEVER} if it has no wound. */
    long woundedAt = NEVER;
    /** Whether its wound is dressed. */
    boolean bandaged;
    /** When it went lame, or {@link #NEVER} if it isn't. */
    long lameAt = NEVER;
    /** Whether its lame leg is set in a splint. */
    boolean splinted;
    /** Until when (game time) a vaccine keeps it from falling sick. */
    long vaccinatedUntil = NEVER;
    /** Until when (game time) a dewormer keeps worms off it. */
    long dewormedUntil = NEVER;
    /** Ticks of rest it's had towards healing its next half heart. */
    int mending;

    /** Copies, for the client, of whether it has ticks and worms. Not saved. */
    boolean ticks;
    boolean worms;
    /** What the client was last told, so the server only sends again when it changes. Not saved. */
    int syncedView = -1;
    long syncedVaccine = NEVER;
    long syncedDewormer = NEVER;

    public VetRecord() {
    }

    private VetRecord(long woundedAt, boolean bandaged, long lameAt, boolean splinted, long vaccinatedUntil, long dewormedUntil,
            int mending) {
        this.woundedAt = woundedAt;
        this.bandaged = bandaged;
        this.lameAt = lameAt;
        this.splinted = splinted;
        this.vaccinatedUntil = vaccinatedUntil;
        this.dewormedUntil = dewormedUntil;
        this.mending = mending;
    }

    public static final Codec<VetRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.optionalFieldOf("wounded_at", NEVER).forGetter(record -> record.woundedAt),
            Codec.BOOL.optionalFieldOf("bandaged", false).forGetter(record -> record.bandaged),
            Codec.LONG.optionalFieldOf("lame_at", NEVER).forGetter(record -> record.lameAt),
            Codec.BOOL.optionalFieldOf("splinted", false).forGetter(record -> record.splinted),
            Codec.LONG.optionalFieldOf("vaccinated_until", NEVER).forGetter(record -> record.vaccinatedUntil),
            Codec.LONG.optionalFieldOf("dewormed_until", NEVER).forGetter(record -> record.dewormedUntil),
            Codec.INT.optionalFieldOf("mending", 0).forGetter(record -> record.mending)
    ).apply(instance, VetRecord::new));

    /** Sends the client what the board and the Stethoscope show. */
    public static final AttachmentSyncHandler<VetRecord> SYNC = new AttachmentSyncHandler<>() {
        @Override
        public void write(RegistryFriendlyByteBuf buf, VetRecord record, boolean initialSync) {
            buf.writeByte(record.view());
            buf.writeLong(record.vaccinatedUntil);
            buf.writeLong(record.dewormedUntil);
        }

        @Override
        public VetRecord read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable VetRecord previous) {
            VetRecord record = previous != null ? previous : new VetRecord();
            int view = buf.readByte();
            // The client only needs to know whether: any time in the past will do.
            record.woundedAt = (view & WOUNDED) != 0 ? 0L : NEVER;
            record.bandaged = (view & BANDAGED) != 0;
            record.lameAt = (view & LAME) != 0 ? 0L : NEVER;
            record.splinted = (view & SPLINTED) != 0;
            record.ticks = (view & TICKS) != 0;
            record.worms = (view & WORMS) != 0;
            record.vaccinatedUntil = buf.readLong();
            record.dewormedUntil = buf.readLong();
            return record;
        }
    };

    private static final int WOUNDED = 1;
    private static final int BANDAGED = 2;
    private static final int LAME = 4;
    private static final int SPLINTED = 8;
    private static final int TICKS = 16;
    private static final int WORMS = 32;

    /** One number that changes whenever whether it's wounded, lame, treated, ticky or wormy changes. */
    int view() {
        return (isWounded() ? WOUNDED : 0) | (bandaged ? BANDAGED : 0) | (isLame() ? LAME : 0) | (splinted ? SPLINTED : 0)
                | (ticks ? TICKS : 0) | (worms ? WORMS : 0);
    }

    /** Whether there's nothing on the record worth saving. */
    boolean isBlank() {
        return woundedAt == NEVER && lameAt == NEVER && vaccinatedUntil == NEVER && dewormedUntil == NEVER && mending == 0;
    }

    public boolean isWounded() {
        return woundedAt != NEVER;
    }

    public boolean isBandaged() {
        return isWounded() && bandaged;
    }

    public boolean isLame() {
        return lameAt != NEVER;
    }

    public boolean isSplinted() {
        return isLame() && splinted;
    }

    /** Whether it had ticks when the server last looked. Only kept up to date for the client. */
    public boolean hasTicks() {
        return ticks;
    }

    /** Whether it had worms when the server last looked. Only kept up to date for the client. */
    public boolean hasWorms() {
        return worms;
    }

    public long vaccinatedUntil() {
        return vaccinatedUntil;
    }

    public long dewormedUntil() {
        return dewormedUntil;
    }

    public boolean isVaccinated(long now) {
        return now < vaccinatedUntil;
    }

    public boolean isDewormed(long now) {
        return now < dewormedUntil;
    }

    public long woundedAt() {
        return woundedAt;
    }

    public long lameAt() {
        return lameAt;
    }
}
