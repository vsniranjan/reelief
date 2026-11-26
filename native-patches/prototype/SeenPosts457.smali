# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/SeenPosts457;
.super Ljava/lang/Object;

# Only filter newly delivered Following items, including native cache delivery.
# Keep response cursors, end markers and non-post units under Instagram's control.
.method public static filter(LX/00u4;Ljava/util/List;)Ljava/util/List;
    .locals 9
    :try_start
    if-eqz p1, :original
    iget-object v0, p0, LX/00u4;->A05:LX/0Kel;
    invoke-interface {v0}, LX/0Kel;->getModuleName()Ljava/lang/String;
    move-result-object v0
    invoke-static {v0}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->isFollowing(Ljava/lang/String;)Z
    move-result v0
    if-eqz v0, :original
    iget-object v0, p0, LX/00u4;->A03:Lcom/instagram/common/session/UserSession;
    iget-object v0, v0, Lcom/instagram/common/session/UserSession;->userId:Ljava/lang/String;
    invoke-static {v0}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->beginFollowing(Ljava/lang/String;)V
    new-instance v1, Ljava/util/ArrayList;
    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V
    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;
    move-result-object v2
    const/4 v7, 0x0
    :loop
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z
    move-result v3
    if-eqz v3, :finished
    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;
    move-result-object v3
    instance-of v4, v3, LX/02AP;
    if-eqz v4, :keep
    move-object v4, v3
    check-cast v4, LX/02AP;
    iget-object v4, v4, LX/02AP;->A0y:Lcom/instagram/feed/media/Media;
    if-eqz v4, :keep
    iget-object v5, v4, Lcom/instagram/feed/media/Media;->A0C:Ljava/lang/String;
    invoke-virtual {v4}, Lcom/instagram/feed/media/Media;->A6e()Ljava/lang/Long;
    move-result-object v4
    invoke-static {v0, v5, v4}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->keep(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Long;)Z
    move-result v6
    if-nez v6, :keep
    const/4 v7, 0x1
    goto :loop
    :keep
    invoke-virtual {v1, v3}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    goto :loop
    :finished
    if-eqz v7, :original
    invoke-virtual {v1}, Ljava/util/ArrayList;->isEmpty()Z
    move-result v3
    if-eqz v3, :return_filtered
    # An empty delivery leaves Instagram's initial local_shimmer row in place.
    # A real native demarcator replaces that row through the normal adapter path.
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/SeenPosts457;->caughtUp()LX/02AP;
    move-result-object v3
    invoke-virtual {v1, v3}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    :return_filtered
    return-object v1
    :try_end
    .catch Ljava/lang/Exception; {:try_start .. :try_end} :failed
    :failed
    move-exception v8
    :original
    return-object p1
.end method

# Hooked before sampling/analytics work, only for a qualified viewed impression.
.method public static viewed(LX/06pO;Lcom/instagram/feed/media/Media;LX/0Kel;Ljava/lang/String;)V
    .locals 4
    :try_start
    if-eqz p1, :done
    if-eqz p2, :done
    invoke-interface {p2}, LX/0Kel;->getModuleName()Ljava/lang/String;
    move-result-object v2
    invoke-static {v2, p3}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->isViewed(Ljava/lang/String;Ljava/lang/String;)Z
    move-result v3
    if-eqz v3, :done
    iget-object v0, p0, LX/06pO;->A00:Lcom/instagram/common/session/UserSession;
    iget-object v0, v0, Lcom/instagram/common/session/UserSession;->userId:Ljava/lang/String;
    # A viewed carousel slide belongs to its parent post, not a separate feed item.
    invoke-virtual {p1}, Lcom/instagram/feed/media/Media;->A6x()Ljava/lang/String;
    move-result-object v1
    if-nez v1, :record
    iget-object v1, p1, Lcom/instagram/feed/media/Media;->A0C:Ljava/lang/String;
    :record
    invoke-static {v0, v1, v2, p3}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->markViewed(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    :try_end
    .catch Ljava/lang/Exception; {:try_start .. :try_end} :failed
    :done
    return-void
    :failed
    move-exception v3
    return-void
.end method

# Carousel container impressions bypass the standard 06pO builders entirely.
.method public static viewedCarousel(LX/08Lb;Ljava/lang/Object;)V
    .locals 5
    :try_start
    instance-of v0, p0, LX/014f;
    if-eqz v0, :done
    instance-of v0, p1, Lcom/instagram/feed/media/Media;
    if-eqz v0, :done
    check-cast p0, LX/014f;
    check-cast p1, Lcom/instagram/feed/media/Media;
    iget-object v0, p0, LX/014f;->A00:Lcom/instagram/common/session/UserSession;
    iget-object v0, v0, Lcom/instagram/common/session/UserSession;->userId:Ljava/lang/String;
    iget-object v2, p0, LX/014f;->A01:LX/0Kel;
    invoke-interface {v2}, LX/0Kel;->getModuleName()Ljava/lang/String;
    move-result-object v2
    const-string v3, "viewed_impression"
    invoke-static {v2, v3}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->isViewed(Ljava/lang/String;Ljava/lang/String;)Z
    move-result v4
    if-eqz v4, :done
    invoke-virtual {p1}, Lcom/instagram/feed/media/Media;->A6x()Ljava/lang/String;
    move-result-object v1
    if-nez v1, :record
    iget-object v1, p1, Lcom/instagram/feed/media/Media;->A0C:Ljava/lang/String;
    :record
    invoke-static {v0, v1, v2, v3}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->markViewed(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    :try_end
    .catch Ljava/lang/Exception; {:try_start .. :try_end} :failed
    :done
    return-void
    :failed
    move-exception v4
    return-void
.end method

# Build the same modern demarcator content type used by the native feed parser.
# Redex has removed the leaf model constructor; its generated serializers call
# the public 08Cl(String) ancestor constructor directly after new-instance.
.method public static caughtUp()LX/02AP;
    .locals 5
    new-instance v0, LX/04GQ;
    const-string v1, "XDTEndOfFeedDemarcator"
    invoke-direct {v0, v1}, LX/08Cl;-><init>(Ljava/lang/String;)V
    const-string v1, "reelief_caught_up"
    iput-object v1, v0, LX/04GQ;->A0C:Ljava/lang/String;
    const-string v2, "You're all caught up"
    iput-object v2, v0, LX/04GQ;->A0G:Ljava/lang/String;
    const-string v2, "New posts from people you follow will appear here."
    iput-object v2, v0, LX/04GQ;->A0F:Ljava/lang/String;
    sget-object v2, LX/05A8;->A0I:LX/05A8;
    new-instance v3, LX/0041;
    invoke-direct {v3, v0, v2}, LX/0041;-><init>(LX/04GQ;LX/05A8;)V
    new-instance v4, LX/02AP;
    invoke-direct {v4, v3, v2, v1}, LX/02AP;-><init>(LX/09sq;LX/05A8;Ljava/lang/String;)V
    return-object v4
.end method

# Hide only the load-more presentation for this adapter's local terminal marker.
# Native requests, cursors and the separate pull-to-refresh state remain untouched.
.method public static suppressFooter(Ljava/lang/Object;)Z
    .locals 3
    :try_start_footer
    instance-of v0, p0, LX/06eT;
    if-eqz v0, :show_footer
    check-cast p0, LX/06eT;
    iget-object v0, p0, LX/06eT;->A02:LX/0jtN;
    invoke-interface {v0}, LX/0jtN;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, LX/06bG;
    iget-object v0, v0, LX/06bG;->A0d:LX/0Kel;
    invoke-interface {v0}, LX/0Kel;->getModuleName()Ljava/lang/String;
    move-result-object v0
    invoke-static {v0}, Ldev/niranjan/reelblocker/prototype/SeenPosts;->isFollowing(Ljava/lang/String;)Z
    move-result v0
    if-eqz v0, :show_footer
    iget-object v0, p0, LX/06eT;->A00:LX/0jtN;
    invoke-interface {v0}, LX/0jtN;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, LX/06fC;
    invoke-virtual {v0}, LX/06fC;->A1G()Ljava/util/List;
    move-result-object v0
    invoke-interface {v0}, Ljava/util/List;->size()I
    move-result v1
    if-eqz v1, :show_footer
    add-int/lit8 v1, v1, -0x1
    invoke-interface {v0, v1}, Ljava/util/List;->get(I)Ljava/lang/Object;
    move-result-object v0
    instance-of v1, v0, LX/02AP;
    if-eqz v1, :show_footer
    check-cast v0, LX/02AP;
    invoke-virtual {v0}, LX/02AP;->A0D()Ljava/lang/String;
    move-result-object v0
    const-string v1, "reelief_caught_up"
    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v0
    return v0
    :try_end_footer
    .catch Ljava/lang/Exception; {:try_start_footer .. :try_end_footer} :footer_failed
    :footer_failed
    move-exception v0
    :show_footer
    const/4 v0, 0x0
    return v0
.end method
