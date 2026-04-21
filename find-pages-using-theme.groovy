import com.liferay.portal.kernel.model.Group
import com.liferay.portal.kernel.model.Layout
import com.liferay.portal.kernel.model.LayoutSet
import com.liferay.portal.kernel.service.GroupLocalServiceUtil
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil
import com.liferay.portal.kernel.service.LayoutSetLocalServiceUtil
import com.liferay.portal.kernel.util.PortalUtil

// ============================================================
// À PERSONNALISER : ID de votre thème (ex: "montheme_WAR_monthemetheme")
// Pour lister tous les thèmes présents dans l'instance :
//   LayoutLocalServiceUtil.getLayouts(-1, -1).collect { it.getThemeId() }.unique().each { println it }
// ============================================================
def THEME_ID = "montheme_WAR_monthemetheme"

def companyId = PortalUtil.getDefaultCompanyId()
def pagesTrouvees = []
def layoutSetsTrouves = []
def totalPages = 0
def totalLayoutSets = 0

def groups = GroupLocalServiceUtil.getCompanyGroups(companyId, -1, -1)

groups.each { Group group ->
    def siteName = group.getName(Locale.getDefault()) ?: group.getGroupKey()

    // ----------------------------------------------------------
    // 1) Thème configuré au niveau site (LayoutSet) — pages
    //    publiques et pages privées sont deux LayoutSets distincts.
    //    Les pages du site sans thème propre héritent de ce thème.
    // ----------------------------------------------------------
    [false, true].each { boolean privateLayout ->
        try {
            LayoutSet layoutSet = LayoutSetLocalServiceUtil.getLayoutSet(
                group.getGroupId(), privateLayout)
            totalLayoutSets++
            if (layoutSet.getThemeId() == THEME_ID) {
                layoutSetsTrouves << [
                    site   : siteName,
                    groupId: group.getGroupId(),
                    scope  : privateLayout ? "pages privées" : "pages publiques"
                ]
            }
        } catch (ignored) {
            // Certains groupes n'ont pas de LayoutSet pour un côté donné
        }
    }

    // ----------------------------------------------------------
    // 2) Thème effectif sur chaque page.
    //    Layout.getThemeId() retourne le thème propre à la page, et
    //    retombe automatiquement sur celui du LayoutSet si la page
    //    n'en a pas défini — donc l'héritage est couvert.
    // ----------------------------------------------------------
    def publicLayouts  = LayoutLocalServiceUtil.getLayouts(group.getGroupId(), false)
    def privateLayouts = LayoutLocalServiceUtil.getLayouts(group.getGroupId(), true)

    (publicLayouts + privateLayouts).each { Layout layout ->
        totalPages++
        def effectiveTheme = layout.getThemeId()
        if (effectiveTheme != THEME_ID) return

        // Déterminer la source : thème propre à la page ou hérité du LayoutSet.
        // Edge case : si une page a un thème propre identique à celui du LayoutSet,
        // on le classera en "héritée" — ce qui reste fonctionnellement équivalent.
        def layoutSetTheme = layout.getLayoutSet()?.getThemeId()
        def source = (layoutSetTheme == THEME_ID) ? "héritée" : "directe"

        pagesTrouvees << [
            site       : siteName,
            groupId    : group.getGroupId(),
            page       : layout.getName(Locale.getDefault()),
            friendlyURL: layout.getFriendlyURL(),
            type       : layout.isPrivateLayout() ? "privée" : "publique",
            plid       : layout.getPlid(),
            source     : source
        ]
    }
}

// ============================================================
// Affichage des résultats
// ============================================================
println "=========================================================="
println "Thème recherché                          : ${THEME_ID}"
println "LayoutSets analysés                      : ${totalLayoutSets}"
println "LayoutSets utilisant ce thème (site)     : ${layoutSetsTrouves.size()}"
println "Pages analysées                          : ${totalPages}"
println "Pages utilisant ce thème (direct+hérité) : ${pagesTrouvees.size()}"
println "=========================================================="

if (!layoutSetsTrouves.isEmpty()) {
    println "\n## Thème appliqué au niveau site (LayoutSet) :"
    layoutSetsTrouves.groupBy { it.site }.each { siteName, entries ->
        println "  - ${siteName} (groupId=${entries[0].groupId})"
        entries.each { e -> println "      · ${e.scope}" }
    }
}

if (!pagesTrouvees.isEmpty()) {
    println "\n## Pages utilisant ce thème :"
    pagesTrouvees.groupBy { it.site }.each { siteName, pages ->
        println "\n### Site : ${siteName}"
        pages.each { p ->
            println "  - [${p.type}] [${p.source}] ${p.page}  " +
                    "(URL: ${p.friendlyURL}, plid=${p.plid})"
        }
    }
} else {
    println "\nAucune page n'utilise ce thème."
}
