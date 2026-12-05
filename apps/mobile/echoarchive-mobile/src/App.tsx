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