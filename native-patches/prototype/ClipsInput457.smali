# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/ClipsInput457;
.super Ljava/lang/ref/WeakReference;
.implements Ljava/lang/Runnable;

.method public constructor <init>(Landroidx/viewpager2/widget/ViewPager2;)V
    .locals 0
    invoke-direct {p0, p1}, Ljava/lang/ref/WeakReference;-><init>(Ljava/lang/Object;)V
    return-void
.end method

.method public static track(Landroidx/viewpager2/widget/ViewPager2;)V
    .locals 1
    if-eqz p0, :done
    new-instance v0, Ldev/niranjan/reelblocker/prototype/ClipsInput457;
    invoke-direct {v0, p0}, Ldev/niranjan/reelblocker/prototype/ClipsInput457;-><init>(Landroidx/viewpager2/widget/ViewPager2;)V
    invoke-static {p0, v0}, Ldev/niranjan/reelblocker/prototype/ReelPause;->trackPager(Landroid/view/View;Ljava/lang/Runnable;)V
    :done
    return-void
.end method

.method public run()V
    .locals 2
    invoke-virtual {p0}, Ljava/lang/ref/WeakReference;->get()Ljava/lang/Object;
    move-result-object v0
    if-eqz v0, :done
    check-cast v0, Landroidx/viewpager2/widget/ViewPager2;
    const/4 v1, 0x0
    invoke-virtual {v0, v1}, Landroidx/viewpager2/widget/ViewPager2;->setUserInputEnabled(Z)V
    :done
    return-void
.end method
