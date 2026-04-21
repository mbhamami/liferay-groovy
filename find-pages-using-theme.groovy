import com.liferay.portal.kernel.model.Group
import com.liferay.portal.kernel.model.Layout
import com.liferay.portal.kernel.service.GroupLocalServiceUtil
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil
import com.liferay.portal.kernel.util.PortalUtil

// ============================================================
// À PERSONNALISER : ID de votre thème (ex: "montheme_WAR_monthemetheme")
// Vous pouvez le trouver via : Control Panel > Sites > [votre site] > Look and Feel
// ============================================================
def THEME_ID = "montheme_WAR_monthemetheme"

def companyId = PortalUtil.getDefaultCompanyId()
def pagesTrouvees = []
def totalPages = 0

// Parcours de tous les sites (groupes) de la société
def groups = GroupLocalServiceUtil.getCompanyGroups(companyId, -1, -1)

groups.each { Group group ->
    // On ignore les groupes non-site (User Personal Site, Control Panel, etc.)
    // Décommentez la ligne suivante si vous voulez ne traiter que les "vrais" sites
    // if (!group.isSite()) return

    // Pages publiques (privateLayout = false)
    def publicLayouts = LayoutLocalServiceUtil.getLayouts(group.getGroupId(), false)
    // Pages privées (privateLayout = true)
    def privateLayouts = LayoutLocalServiceUtil.getLayouts(group.getGroupId(), true)

    (publicLayouts + privateLayouts).each { Layout layout ->
        totalPages++
        if (layout.getThemeId() == THEME_ID) {
            pagesTrouvees << [
                site      : group.getName(Locale.getDefault()) ?: group.getGroupKey(),
                groupId   : group.getGroupId(),
                page      : layout.getName(Locale.getDefault()),
                friendlyURL: layout.getFriendlyURL(),
                type      : layout.isPrivateLayout() ? "privée" : "publique",
                plid      : layout.getPlid()
            ]
        }
    }
}

// ============================================================
// Affichage des résultats
// ============================================================
println "=========================================================="
println "Thème recherché : ${THEME_ID}"
println "Pages analysées : ${totalPages}"
println "Pages utilisant ce thème : ${pagesTrouvees.size()}"
println "=========================================================="

pagesTrouvees.groupBy { it.site }.each { siteName, pages ->
    println "\n### Site : ${siteName}"
    pages.each { p ->
        println "  - [${p.type}] ${p.page}  (URL: ${p.friendlyURL}, plid=${p.plid})"
    }
}

if (pagesTrouvees.isEmpty()) {
    println "\nAucune page n'utilise ce thème."
}
