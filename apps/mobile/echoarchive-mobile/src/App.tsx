import React from 'react';
import { NavigationContainer } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { AuthProvider, useAuth } from './features/authentication/contexts/AuthContext';
import LoginScreen from './features/authentication/screens/LoginScreen';
import DashboardScreen from './features/authentication/screens/DashboardScreen';
import SearchScreen from './features/search/screens/SearchScreen';
import SourceDetailScreen from './features/search/screens/SourceDetailScreen';
import AiHomeScreen from './features/ai/screens/AiHomeScreen';
import AiChatScreen from './features/ai/screens/AiChatScreen';
import CommunityHomeScreen from './features/community/screens/CommunityHomeScreen';
import DiscussionDetailScreen from './features/community/screens/DiscussionDetailScreen';
import ContributionFormScreen from './features/community/screens/ContributionFormScreen';
import DiscoveryExplorerScreen from './features/discovery/screens/DiscoveryExplorerScreen';
import DiscoverHomeScreen from './features/discovery-intelligence/screens/DiscoverHomeScreen';
import ResearchPathwayScreen from './features/discovery-intelligence/screens/ResearchPathwayScreen';
import InteroperabilityHomeScreen from './features/interoperability/screens/InteroperabilityHomeScreen';
import IiifViewerScreen from './features/interoperability/screens/IiifViewerScreen';
import PrivacyGovernanceScreen from './features/governance/screens/PrivacyGovernanceScreen';
import AnalyticsOverviewScreen from './features/analytics/screens/AnalyticsOverviewScreen';

const Stack = createNativeStackNavigator();

function AppRoutes() {
  const { isAuthenticated } = useAuth();

  return (
    <Stack.Navigator>
      {isAuthenticated ? (
        <>
          <Stack.Screen name="Dashboard" component={DashboardScreen} />
          <Stack.Screen name="Search" component={SearchScreen} options={{ title: 'Knowledge Search' }} />
          <Stack.Screen name="SourceDetail" component={SourceDetailScreen} options={{ title: 'Source Reference' }} />
          <Stack.Screen name="AiHome" component={AiHomeScreen} options={{ title: 'AI Cultural Discovery' }} />
          <Stack.Screen name="AiChat" component={AiChatScreen} options={{ title: 'Research Chat' }} />
          <Stack.Screen name="CommunityHome" component={CommunityHomeScreen} options={{ title: 'Community' }} />
          <Stack.Screen name="DiscussionDetail" component={DiscussionDetailScreen} options={{ title: 'Discussion' }} />
          <Stack.Screen name="ContributionForm" component={ContributionFormScreen} options={{ title: 'Propose Knowledge' }} />
          <Stack.Screen name="DiscoveryExplorer" component={DiscoveryExplorerScreen} options={{ title: 'Map & Timeline' }} />
          <Stack.Screen name="DiscoverHome" component={DiscoverHomeScreen} options={{ title: 'AI Discover' }} />
          <Stack.Screen name="ResearchPathway" component={ResearchPathwayScreen} options={{ title: 'Research Pathways' }} />
          <Stack.Screen name="InteroperabilityHome" component={InteroperabilityHomeScreen} options={{ title: 'Integrations' }} />
          <Stack.Screen name="IiifViewer" component={IiifViewerScreen} options={{ title: 'IIIF Viewer' }} />
          <Stack.Screen name="PrivacyGovernance" component={PrivacyGovernanceScreen} options={{ title: 'Privacy & Rights' }} />
          <Stack.Screen name="AnalyticsOverview" component={AnalyticsOverviewScreen} options={{ title: 'Analytics & Impact' }} />
        </>
      ) : (
        <Stack.Screen name="Login" component={LoginScreen} />
      )}
    </Stack.Navigator>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <NavigationContainer>
        <AppRoutes />
      </NavigationContainer>
    </AuthProvider>
  );
}