# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/ReelsAdFilter457;
.super Ljava/lang/Object;

# Independent of limitReels(): applies during unrestricted playback too.
.method public static shouldHide(LX/075A;)Z
    .locals 1
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->hideReelsAds()Z
    move-result v0
    if-eqz v0, :keep
    if-eqz p0, :keep
    invoke-virtual {p0}, LX/075A;->EiT()Z
    move-result v0
    if-nez v0, :hide
    # Also cover media carrying sponsorship metadata before the item flag is set.
    invoke-virtual {p0}, LX/075A;->A0K()LX/05vO;
    move-result-object v0
    if-nez v0, :hide
    :keep
    const/4 v0, 0x0
    return v0
    :hide
    const/4 v0, 0x1
    return v0
.end method

# Copy only when an ad is found. Never mutate caller-owned/cached lists.
.method public static filter(Ljava/util/List;)Ljava/util/List;
    .locals 5
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->hideReelsAds()Z
    move-result v0
    if-eqz v0, :original
    if-eqz p0, :original
    const/4 v0, 0x0
    const/4 v1, 0x0
    invoke-interface {p0}, Ljava/util/List;->size()I
    move-result v2
    :loop
    if-ge v1, v2, :done
    invoke-interface {p0, v1}, Ljava/util/List;->get(I)Ljava/lang/Object;
    move-result-object v3
    instance-of v4, v3, LX/075A;
    if-eqz v4, :keep
    check-cast v3, LX/075A;
    invoke-static {v3}, Ldev/niranjan/reelblocker/prototype/ReelsAdFilter457;->shouldHide(LX/075A;)Z
    move-result v4
    if-eqz v4, :keep
    if-nez v0, :next
    new-instance v0, Ljava/util/ArrayList;
    invoke-interface {p0}, Ljava/util/List;->size()I
    move-result v4
    invoke-direct {v0, v4}, Ljava/util/ArrayList;-><init>(I)V
    const/4 v4, 0x0
    invoke-interface {p0, v4, v1}, Ljava/util/List;->subList(II)Ljava/util/List;
    move-result-object v4
    invoke-virtual {v0, v4}, Ljava/util/ArrayList;->addAll(Ljava/util/Collection;)Z
    goto :next
    :keep
    if-eqz v0, :next
    invoke-virtual {v0, v3}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    :next
    add-int/lit8 v1, v1, 0x1
    goto :loop
    :done
    if-eqz v0, :original
    return-object v0
    :original
    return-object p0
.end method
