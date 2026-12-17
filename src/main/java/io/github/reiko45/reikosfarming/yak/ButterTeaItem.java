package io.github.reiko45.reikosfarming.yak;

import io.github.reiko45.reikosfarming.teahouse.TeaItem;

/**
 * A wooden bowl of Butter Tea from the {@link TeaChurnBlock Tea Churn}: drunk like the other teas, leaving the bowl. Its tags do
 * the rest: it's a tea ({@code reikosfarming:tea_drinks}, a minute of Haste), it warms you through
 * ({@code reikosfarming:warming_foods}), and it pours into a Teacup ({@code reikosfarming:teacup_drinks}).
 */
public class ButterTeaItem extends TeaItem {
    public ButterTeaItem(Properties properties) {
        super(Perk.NONE, properties);
    }
}
