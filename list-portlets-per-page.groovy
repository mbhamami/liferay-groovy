import com.liferay.portal.kernel.model.Group
import com.liferay.portal.kernel.model.Layout
import com.liferay.portal.kernel.model.LayoutTypePortlet
import com.liferay.portal.kernel.model.Portlet
import com.liferay.portal.kernel.service.GroupLocalServiceUtil
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil
import com.liferay.portal.kernel.util.PortalUtil

// ============================================================
// À PERSONNALISER : groupKey du site à analyser (ex: "Guest").
// Pour lister les sites disponibles :
//   GroupLocalServiceUtil.getCompanyGroups(PortalUtil.defaultCompanyId, -1, -1)
//     .findAll { it.isSite() }
//     .each { println "${it.groupKey}  ->  ${it.getName(Locale.default)}" }
// ============================================================
def SITE_KEY = "Guest"

def companyId = PortalUtil.getDefaultCompanyId()
def group = GroupLocalServiceUtil.getGroup(companyId, SITE_KEY)

println "=========================================================="
println "Site : ${group.getName(Locale.getDefault())} (groupId=${group.getGroupId()})"
println "=========================================================="

def afficherPortlets = { Layout layout ->
    def label = "[${layout.isPrivateLayout() ? 'privée' : 'publique'}] " +
                "${layout.getName(Locale.getDefault())} " +
                "(${layout.getFriendlyURL()}, plid=${layout.getPlid()})"

    def layoutType = layout.getLayoutType()
    if (!(layoutType instanceof LayoutTypePortlet)) {
        println "\n--- ${label}"
        println "    (page non-portlet : type=${layout.getType()})"
        return
    }

    LayoutTypePortlet ltp = (LayoutTypePortlet) layoutType
    // getAllPortlets() inclut les portlets statiques (liferay-portlet.xml)
    // ET les portlets ajoutés dynamiquement par les utilisateurs.
    def portlets = ltp.getAllPortlets()

    println "\n--- ${label} — ${portlets.size()} portlet(s)"
    portlets.each { Portlet p ->
        def displayName = p.getDisplayName() ?: "(sans display name)"
        def instanceable = p.isInstanceable() ? " [instanciable]" : ""
        println "    · ${p.getPortletId()}  —  ${displayName}${instanceable}"
    }
}

def publicLayouts  = LayoutLocalServiceUtil.getLayouts(group.getGroupId(), false)
def privateLayouts = LayoutLocalServiceUtil.getLayouts(group.getGroupId(), true)

println "\n## Pages publiques (${publicLayouts.size()} pages)"
publicLayouts.each(afficherPortlets)

println "\n## Pages privées (${privateLayouts.size()} pages)"
privateLayouts.each(afficherPortlets)
