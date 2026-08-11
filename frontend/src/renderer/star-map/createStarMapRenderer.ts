import * as THREE from 'three'

import type { SystemNode, TransitLink } from '../../api/universe-types'
import { skyTexturePath, starSecuritySpritePath } from '../../assets/manifest/art-manifest'

export interface StarMapSelection {
  systemId: string | null
}

export interface StarMapViewState {
  selectedSystemId: string | null
  pilotSystemId: string | null
  destinationSystemId: string | null
  routeSystemIds: string[]
}

export interface StarMapRenderer {
  setData: (systems: SystemNode[], links: TransitLink[], view: StarMapViewState) => void
  focusSystem: (system: SystemNode | null) => void
  resize: (width: number, height: number) => void
  dispose: () => void
}

const REGION_COLOR: Record<string, number> = {
  CORE_HIGH: 0x3db8a0,
  BORDER_HIGH: 0x6eb8ff,
  LOW: 0xc8922a,
  NULL: 0xb85a5a,
  FAR: 0x9b7bde,
}

/**
 * Three.js 星图渲染器：只消费稳定 ID 与坐标，不保存领域权威状态。
 */
export function createStarMapRenderer(
  canvas: HTMLCanvasElement,
  onSelect: (selection: StarMapSelection) => void,
  onSetDestination?: (systemId: string) => void,
): StarMapRenderer {
  const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  renderer.setClearColor(0x070b14, 1)

  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 500)
  camera.position.set(0, -70, 55)
  camera.lookAt(0, 0, 0)

  const systemsGroup = new THREE.Group()
  const linksGroup = new THREE.Group()
  const markersGroup = new THREE.Group()
  scene.add(linksGroup)
  scene.add(systemsGroup)
  scene.add(markersGroup)

  const textureLoader = new THREE.TextureLoader()
  const spriteCache = new Map<string, THREE.Texture | null>()
  let skyMesh: THREE.Mesh | null = null
  const raycaster = new THREE.Raycaster()
  const pointer = new THREE.Vector2()
  let systemMeshes: THREE.Object3D[] = []
  let systemsById = new Map<string, SystemNode>()
  let animationId = 0
  let disposed = false

  const pan = { x: 0, y: 0 }
  let scale = 1
  let dragging = false
  let lastX = 0
  let lastY = 0
  let lastClickAt = 0
  let lastClickId: string | null = null

  function colorForRegion(regionTier: string): number {
    return REGION_COLOR[regionTier] ?? 0x7f92a6
  }

  function loadSpriteTexture(url: string): Promise<THREE.Texture | null> {
    if (spriteCache.has(url)) {
      return Promise.resolve(spriteCache.get(url) ?? null)
    }
    return new Promise((resolve) => {
      textureLoader.load(
        url,
        (texture) => {
          spriteCache.set(url, texture)
          resolve(texture)
        },
        undefined,
        () => {
          spriteCache.set(url, null)
          resolve(null)
        },
      )
    })
  }

  void loadSpriteTexture(skyTexturePath('void')).then((texture) => {
    if (!texture || disposed || skyMesh) {
      return
    }
    texture.colorSpace = THREE.SRGBColorSpace
    const geometry = new THREE.SphereGeometry(200, 32, 16)
    const material = new THREE.MeshBasicMaterial({
      map: texture,
      side: THREE.BackSide,
      depthWrite: false,
    })
    skyMesh = new THREE.Mesh(geometry, material)
    scene.add(skyMesh)
  })

  function clearGroup(group: THREE.Group): void {
    while (group.children.length > 0) {
      const child = group.children.pop()
      child?.removeFromParent()
    }
  }

  function addRing(system: SystemNode, color: number, radius: number, opacity = 0.95): void {
    const geometry = new THREE.RingGeometry(radius * 0.7, radius, 32)
    const material = new THREE.MeshBasicMaterial({
      color,
      transparent: true,
      opacity,
      side: THREE.DoubleSide,
      depthWrite: false,
    })
    const ring = new THREE.Mesh(geometry, material)
    ring.position.set(system.x, system.y, system.z * 0.35 + 0.2)
    ring.rotation.x = Math.PI / 2
    markersGroup.add(ring)
  }

  async function setData(systems: SystemNode[], links: TransitLink[], view: StarMapViewState): Promise<void> {
    clearGroup(systemsGroup)
    clearGroup(linksGroup)
    clearGroup(markersGroup)
    systemMeshes = []
    systemsById = new Map(systems.map((system) => [system.systemId, system]))

    const routeSet = new Set(view.routeSystemIds)
    const byId = systemsById

    for (const link of links) {
      const from = byId.get(link.fromSystemId)
      const to = byId.get(link.toSystemId)
      if (!from || !to) {
        continue
      }
      const onRoute = routeSet.has(link.fromSystemId) && routeSet.has(link.toSystemId)
      const geometry = new THREE.BufferGeometry().setFromPoints([
        new THREE.Vector3(from.x, from.y, from.z * 0.35),
        new THREE.Vector3(to.x, to.y, to.z * 0.35),
      ])
      const material = new THREE.LineBasicMaterial({
        color: onRoute ? 0xf0d78c : link.linkType === 'RIFT' ? 0xc8922a : 0x3d5a6e,
        transparent: true,
        opacity: onRoute ? 0.95 : 0.35,
      })
      linksGroup.add(new THREE.Line(geometry, material))
    }

    for (const system of systems) {
      const selected = system.systemId === view.selectedSystemId
      const isPilot = system.systemId === view.pilotSystemId
      const isDest = system.systemId === view.destinationSystemId
      const spriteUrl = starSecuritySpritePath(system.security)
      const texture = await loadSpriteTexture(spriteUrl)
      let object: THREE.Object3D
      if (texture) {
        const material = new THREE.SpriteMaterial({
          map: texture,
          transparent: true,
          depthWrite: false,
          color: colorForRegion(system.regionTier),
        })
        const sprite = new THREE.Sprite(material)
        const size = isPilot || isDest || selected ? 2.6 : 1.55
        sprite.scale.set(size, size, 1)
        object = sprite
      } else {
        const radius = isPilot || isDest || selected ? 1.4 : 0.85
        const geometry = new THREE.SphereGeometry(radius, 12, 12)
        const material = new THREE.MeshBasicMaterial({ color: colorForRegion(system.regionTier) })
        object = new THREE.Mesh(geometry, material)
      }
      object.position.set(system.x, system.y, system.z * 0.35)
      object.userData.systemId = system.systemId
      systemsGroup.add(object)
      systemMeshes.push(object)

      if (isPilot) {
        addRing(system, 0xf0d78c, 2.4)
      }
      if (isDest) {
        addRing(system, 0xff6b4a, 2.1, 0.85)
      }
      if (selected && !isPilot && !isDest) {
        addRing(system, 0xd7e2ec, 1.8, 0.7)
      }
    }
  }

  function focusSystem(system: SystemNode | null): void {
    if (!system) {
      return
    }
    pan.x = system.x
    pan.y = system.y
  }

  function resize(width: number, height: number): void {
    renderer.setSize(width, height, false)
    camera.aspect = width / Math.max(height, 1)
    camera.updateProjectionMatrix()
  }

  function renderFrame(): void {
    if (disposed) {
      return
    }
    camera.position.set(pan.x, pan.y - 70 / scale, 55 / scale)
    camera.lookAt(pan.x, pan.y, 0)
    renderer.render(scene, camera)
    animationId = window.requestAnimationFrame(renderFrame)
  }

  function onPointerDown(event: PointerEvent): void {
    dragging = true
    lastX = event.clientX
    lastY = event.clientY
  }

  function onPointerMove(event: PointerEvent): void {
    if (!dragging) {
      return
    }
    pan.x -= (event.clientX - lastX) * 0.08
    pan.y += (event.clientY - lastY) * 0.08
    lastX = event.clientX
    lastY = event.clientY
  }

  function onPointerUp(event: PointerEvent): void {
    const moved = Math.abs(event.clientX - lastX) + Math.abs(event.clientY - lastY) > 4
    dragging = false
    if (moved) {
      return
    }
    const rect = canvas.getBoundingClientRect()
    pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
    pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
    raycaster.setFromCamera(pointer, camera)
    const hits = raycaster.intersectObjects(systemMeshes, false)
    const systemId = hits.length > 0 ? String(hits[0].object.userData.systemId) : null
    onSelect({ systemId })

    const now = Date.now()
    if (systemId && lastClickId === systemId && now - lastClickAt < 350) {
      onSetDestination?.(systemId)
      lastClickAt = 0
      lastClickId = null
      return
    }
    lastClickAt = now
    lastClickId = systemId
  }

  function onWheel(event: WheelEvent): void {
    event.preventDefault()
    scale = Math.min(3, Math.max(0.45, scale * (event.deltaY > 0 ? 0.92 : 1.08)))
  }

  canvas.addEventListener('pointerdown', onPointerDown)
  canvas.addEventListener('pointermove', onPointerMove)
  canvas.addEventListener('pointerup', onPointerUp)
  canvas.addEventListener('wheel', onWheel, { passive: false })
  animationId = window.requestAnimationFrame(renderFrame)

  return {
    setData: (systems, links, view) => {
      void setData(systems, links, view)
    },
    focusSystem,
    resize,
    dispose() {
      disposed = true
      window.cancelAnimationFrame(animationId)
      canvas.removeEventListener('pointerdown', onPointerDown)
      canvas.removeEventListener('pointermove', onPointerMove)
      canvas.removeEventListener('pointerup', onPointerUp)
      canvas.removeEventListener('wheel', onWheel)
      for (const texture of spriteCache.values()) {
        texture?.dispose()
      }
      renderer.dispose()
    },
  }
}
