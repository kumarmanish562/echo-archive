import { useNavigate } from 'react-router-dom'
import { Button } from '../components/ui/Button'

export function HomePage() {
  const navigate = useNavigate()

  return (
    <div className="min-h-screen">
      <div className="container mx-auto px-4 py-16">
        <div className="text-center max-w-3xl mx-auto">
          <h1 className="text-5xl font-bold mb-6">Preserve History, Discover Culture</h1>
          <p className="text-xl text-gray-600 mb-8">
            EchoArchive is an AI-powered digital cultural heritage preservation and discovery platform.
            Preserve, organize, and share cultural heritage content with advanced AI-powered search.
          </p>
          <div className="flex gap-4 justify-center">
            <Button onClick={() => navigate('/register')} variant="primary" size="lg">
              Get Started
            </Button>
            <Button onClick={() => navigate('/login')} variant="secondary" size="lg">
              Sign In
            </Button>
          </div>
        </div>

        <div className="mt-16 grid grid-cols-1 md:grid-cols-3 gap-8">
          {[
            { title: 'Preserve', description: 'Secure digital preservation of cultural heritage' },
            { title: 'Discover', description: 'AI-powered search and discovery' },
            { title: 'Share', description: 'Collaborative access and sharing' }
          ].map((feature, i) => (
            <div key={i} className="p-6 rounded-lg bg-gray-50 dark:bg-gray-800">
              <h3 className="text-xl font-semibold mb-2">{feature.title}</h3>
              <p className="text-gray-600 dark:text-gray-300">{feature.description}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}